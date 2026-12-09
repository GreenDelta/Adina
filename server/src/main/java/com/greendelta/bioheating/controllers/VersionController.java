package com.greendelta.bioheating.controllers;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/// Returns the version of the application, which is set in the `pom.xml`. It
/// is accessible without login, as it is shown on the about page.
@RestController
@RequestMapping("/api/version")
public class VersionController {

	private final String version;

	public VersionController(@Value("${app.version}") String version) {
		this.version = version;
	}

	@GetMapping
	public ResponseEntity<?> getVersion() {
		return ResponseEntity.ok(Map.of("version", version));
	}
}
