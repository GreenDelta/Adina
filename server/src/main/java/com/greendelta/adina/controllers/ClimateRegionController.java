package com.greendelta.adina.controllers;

import com.greendelta.adina.model.ClimateRegion;
import com.greendelta.adina.model.Database;
import java.util.Comparator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/climate-regions")
public class ClimateRegionController {

	private final Database db;

	public ClimateRegionController(Database db) {
		this.db = db;
	}

	@GetMapping
	public ResponseEntity<?> getClimateRegions() {
		var regions = db.getAll(ClimateRegion.class);
		regions.sort(Comparator.comparingInt(ClimateRegion::number));
		return ResponseEntity.ok(regions);
	}
}
