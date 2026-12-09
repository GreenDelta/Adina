package com.greendelta.bioheating.services;

import com.greendelta.bioheating.predict.BoostPredictor;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/// Loads the prediction model from the classpath once at startup (see
/// `BoostPredictor.load`). When the model cannot be loaded, the application
/// does not start.
@Service
public class ModelService {

	private final BoostPredictor predictor;

	public ModelService() {
		var res = BoostPredictor.load();
		if (res.isError()) {
			throw new IllegalStateException(
				"Failed to load the prediction model: " + res.error()
					+ " (the model must be trained before the application is built,"
					+ " see server/model-training/README.md)"
			);
		}
		predictor = res.value();
		var config = predictor.config();

		var log = LoggerFactory.getLogger(getClass());
		log.info(
			"Loaded prediction model ({}); corrections: heat demand {},"
				+ " peak load {}",
			config.description() != null ? config.description() : "no description",
			config.heatDemand(),
			config.peakLoad()
		);
	}

	public BoostPredictor predictor() {
		return predictor;
	}
}
