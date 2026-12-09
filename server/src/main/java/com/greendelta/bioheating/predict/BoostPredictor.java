package com.greendelta.bioheating.predict;

import com.greendelta.bioheating.model.Building;
import com.greendelta.bioheating.model.ClimateRegion;
import com.greendelta.bioheating.model.WarmWater;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import ml.dmlc.xgboost4j.java.Booster;
import ml.dmlc.xgboost4j.java.XGBoost;

import org.openlca.commons.Res;

/// Loads the two trained models and predicts the heat demand and the peak
/// load of buildings.
///
/// @param heatDemand the model for the annual heat demand in kWh
/// @param peakLoad the model for the peak heating load in kW
/// @param config the configuration with the corrections of the raw outputs
public record BoostPredictor(
	Booster heatDemand,
	Booster peakLoad,
	ModelConfig config
) {

	/// Creates a predictor without corrections of the model outputs.
	public BoostPredictor(Booster heatDemand, Booster peakLoad) {
		this(heatDemand, peakLoad, ModelConfig.NONE);
	}

	/// Loads the two trained models and the model configuration from the
	/// classpath. They are located next to this class, where the model training
	/// writes them: `src/main/resources/com/greendelta/bioheating/predict`.
	public static Res<BoostPredictor> load() {
		return load(BoostPredictor.class::getResourceAsStream, "the classpath");
	}

	/// Loads the two trained models and the model configuration from the
	/// given directory, e.g. directly after a training.
	public static Res<BoostPredictor> load(File dir) {
		if (dir == null || !dir.isDirectory()) {
			return Res.error("Model directory not found: "
				+ (dir != null ? dir.getAbsolutePath() : "null"));
		}
		Source source = name -> {
			var file = new File(dir, name);
			return file.isFile() ? new FileInputStream(file) : null;
		};
		return load(source, dir.getAbsolutePath());
	}

	private static Res<BoostPredictor> load(Source source, String location) {
		var heatDemand = loadBooster(source, location, Target.HEAT_DEMAND);
		if (heatDemand.isError())
			return heatDemand.castError();

		var peakLoad = loadBooster(source, location, Target.PEAK_LOAD);
		if (peakLoad.isError())
			return peakLoad.castError();

		var config = loadConfig(source, location);
		if (config.isError())
			return config.castError();

		return Res.ok(
			new BoostPredictor(heatDemand.value(), peakLoad.value(), config.value())
		);
	}

	/// The booster of the given target.
	public Booster of(Target target) {
		return switch (target) {
			case HEAT_DEMAND -> heatDemand;
			case PEAK_LOAD -> peakLoad;
		};
	}

	/// Returns `true` when the heat demand and the peak load of the given
	/// building can be estimated with the model. This is not the case for
	/// buildings of a type that is not covered by the model (see
	/// `BuildingType.isEstimable`). A building without a type is handled as
	/// the default type of the model.
	public static boolean canEstimate(Building b) {
		return b != null && (b.type() == null || b.type().isEstimable());
	}

	/// Predicts both targets for a single building.
	public Res<Prediction> predict(ClimateRegion region, Building b) {
		if (b == null)
			return Res.error("No building data provided");
		var res = predictAll(region, List.of(b));
		if (res.isError())
			return res.castError();
		return Res.ok(res.value().getFirst());
	}

	/// Predicts both targets for the given buildings. The raw model outputs are
	/// corrected with the configured correction of the target. As the models
	/// predict space heating values, the warm water demand of the building is
	/// added afterwards: its full share to the heat demand and its constant base
	/// load to the peak load.
	///
	/// All buildings must be estimable (see `canEstimate`). The model would
	/// calculate a value for every type code, so buildings of other types are
	/// rejected here instead of returning meaningless values.
	public Res<List<Prediction>> predictAll(
		ClimateRegion region,
		List<Building> buildings
	) {
		if (buildings != null) {
			for (var b : buildings) {
				if (!canEstimate(b)) return Res.error(
					"The building type is not covered by the prediction model: " + b
				);
			}
		}
		var encoded = BuildingEncoder.encode(region, buildings);
		if (encoded.isError()) return encoded.wrapError(
			"Failed to encode building data"
		);
		try {
			var matrix = encoded.value();
			var demands = firstColumn(heatDemand.predict(matrix));
			var peaks = firstColumn(peakLoad.predict(matrix));
			var demandCorrection = config.correctionOf(Target.HEAT_DEMAND);
			var peakCorrection = config.correctionOf(Target.PEAK_LOAD);
			var predictions = new ArrayList<Prediction>(demands.length);
			for (var i = 0; i < demands.length; i++) {
				var building = buildings.get(i);
				var spaceDemand = demandCorrection.apply(demands[i]);
				var spacePeakLoad = peakCorrection.apply(peaks[i]);
				predictions.add(
					new Prediction(
						WarmWater.addToDemand(building, spaceDemand),
						WarmWater.addToPeakLoad(building, spacePeakLoad, spaceDemand)
					)
				);
			}
			return Res.ok(predictions);
		} catch (Exception e) {
			return Res.error("Prediction failed", e);
		}
	}

	private static float[] firstColumn(float[][] predictions) {
		var values = new float[predictions.length];
		for (var i = 0; i < predictions.length; i++) {
			values[i] = predictions[i][0];
		}
		return values;
	}

	private static Res<Booster> loadBooster(
		Source source, String location, Target target
	) {
		var name = target.modelFile();
		try (var in = source.open(name)) {
			if (in == null) return Res.error(
				"Model file " + name + " not found in " + location
			);
			return Res.ok(XGBoost.loadModel(in));
		} catch (Exception e) {
			return Res.error(
				"Failed to load model file " + name + " from " + location, e
			);
		}
	}

	private static Res<ModelConfig> loadConfig(Source source, String location) {
		var name = ModelConfig.FILE_NAME;
		try (var in = source.open(name)) {
			if (in == null) return Res.error(
				"Model configuration " + name + " not found in " + location
			);
			var config = ModelConfig.read(in);
			return config.isError()
				? config.wrapError("Invalid model configuration in " + location)
				: config;
		} catch (Exception e) {
			return Res.error(
				"Failed to read model configuration from " + location, e
			);
		}
	}

	/// Opens a model file by its name; returns `null` if it does not exist.
	@FunctionalInterface
	private interface Source {
		InputStream open(String name) throws IOException;
	}

	/// The predicted values of both targets for one building. Both values include
	/// the warm water demand of the building.
	///
	/// @param heatDemand the total annual heat demand in kWh
	/// @param peakLoad the total peak heating load in kW
	public record Prediction(double heatDemand, double peakLoad) {
	}
}
