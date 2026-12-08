package com.greendelta.bioheating.io;

import com.greendelta.bioheating.predict.BoostPredictor;
import com.greendelta.bioheating.io.citygml.CityGmlImport;
import com.greendelta.bioheating.io.citygml.OsmStreetFetch;
import com.greendelta.bioheating.model.Database;
import com.greendelta.bioheating.model.Project;
import com.greendelta.bioheating.services.ErrorCode;
import com.greendelta.bioheating.services.ErrorCode.Coded;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.NullMarked;
import org.openlca.commons.Res;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@NullMarked
public class ProjectCreator {

	private final Logger log = LoggerFactory.getLogger(getClass());
	private final Database db;
	private final Project project;
	private final List<File> files;
	private final BoostPredictor predictor;
	private boolean withOsmImport = true;

	public ProjectCreator(
		Database db,
		Project project,
		List<File> files,
		BoostPredictor predictor
	) {
		this.db = db;
		this.project = project;
		this.files = files;
		this.predictor = predictor;
	}

	public ProjectCreator withOsmImport(boolean withOsmImport) {
		this.withOsmImport = withOsmImport;
		return this;
	}

	public Coded<Project> call() {
		var failed = ErrorCode.PROJECT_IMPORT_FAILED;
		var imports = importFiles();
		if (imports.isError())
			return failed.wrap(imports);

		var region = determineClimateRegion();
		if (region.isError())
			return failed.wrap(region);

		if (withOsmImport) {
			if (OsmStreetFetch.isAreaTooLarge(project.map()))
				return ErrorCode.PROJECT_AREA_TOO_LARGE.fail(
					"the area of the buildings is too large");
			var osm = importOsm();
			if (osm.isError())
				return failed.wrap(osm);
		}
		return failed.wrap(saveProject());
	}

	/// The supported files in the order in which they are imported: first the
	/// CityGML files (including those extracted from ZIP archives), then the
	/// Excel files, so that Excel rows can update the buildings that were created
	/// from the CityGML data. Unsupported files are skipped. This is
	/// package-private for testing.
	static List<File> orderedFiles(List<File> files) {
		var gml = new ArrayList<File>();
		var excel = new ArrayList<File>();
		for (var file : files) {
			var type = ImportFileType.of(file);
			if (type == ImportFileType.CITY_GML) {
				gml.add(file);
			} else if (type == ImportFileType.EXCEL) {
				excel.add(file);
			}
		}
		gml.addAll(excel);
		return gml;
	}

	/// Imports the CityGML files first and then the Excel files; all other files
	/// are skipped. When no file has a supported type, an error is returned. This
	/// is package-private for testing.
	Res<Project> importFiles() {
		var gml = new ArrayList<File>();
		var excel = new ArrayList<File>();
		for (var file : orderedFiles(files)) {
			var type = ImportFileType.of(file);
			if (type == ImportFileType.CITY_GML) {
				gml.add(file);
			} else if (type == ImportFileType.EXCEL) {
				excel.add(file);
			}
		}
		if (gml.isEmpty() && excel.isEmpty())
			return Res.error("No import files provided");

		if (!gml.isEmpty()) {
			var res = importCityGmlFiles(gml);
			if (res.isError())
				return res;
		}
		for (var file : excel) {
			var res = importExcelFile(file);
			if (res.isError())
				return res;
		}
		return Res.ok(project);
	}

	private Res<Project> importCityGmlFiles(List<File> files) {
		if (files.isEmpty())
			return Res.error("No CityGML file provided");
		try {
			return new CityGmlImport(db, project, files, predictor).call();
		} catch (Exception e) {
			return Res.error("project creation failed during CityGML import", e);
		}
	}

	private Res<Project> importExcelFile(File file) {
		try {
			return new XlsBuildingImport(db, project, file, predictor).call();
		} catch (Exception e) {
			return Res.error("project creation failed during Excel import", e);
		}
	}

	/// Adds the streets from OSM to the project. The project is also created
	/// when the streets could not be fetched, e.g. because the OSM servers are
	/// not available: the UI shows a hint for a project without streets, and
	/// the streets can be added later in a project update (see `ProjectUpdate`).
	private Res<Project> importOsm() {
		var map = project.map();
		if (map == null || map.buildings().isEmpty())
			return Res.error("no buildings found");
		var osm = OsmStreetFetch.into(map);
		if (osm.isError()) {
			log.warn("Create project without streets: {}", osm.error());
		}
		return Res.ok(project);
	}

	/// When CityGML data were provided, the climate region was already determined
	/// in the CityGML import (before the heat demand prediction). Otherwise, we
	/// determine the climate region here.
	private Res<Project> determineClimateRegion() {
		if (project.climateRegion() != null)
			return Res.ok(project);
		var lookup = ClimateRegionLookup.lookup(db, project.map());
		if (lookup.isError())
			return lookup.wrapError("Failed to determine climate region");
		project.climateRegion(lookup.value());
		return Res.ok(project);
	}

	private Res<Project> saveProject() {
		try {
			var next = project.id() == 0
				? db.insert(project)
				: db.update(project);
			return Res.ok(next);
		} catch (Exception e) {
			return Res.error("failed to save project", e);
		}
	}
}
