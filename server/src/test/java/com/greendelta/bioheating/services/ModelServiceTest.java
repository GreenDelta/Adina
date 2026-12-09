package com.greendelta.bioheating.services;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.greendelta.bioheating.TestModel;
import org.junit.jupiter.api.Test;

class ModelServiceTest {

	@Test
	void loadsTheModelFromTheClasspath() {
		assumeTrue(TestModel.isAvailable(), TestModel.MISSING);
		assertNotNull(new ModelService().predictor());
	}

	@Test
	void failsWithAClearMessageWhenTheModelIsMissing() {
		assumeFalse(TestModel.isAvailable(), "the model is available");
		var e = assertThrows(IllegalStateException.class, ModelService::new);
		assertTrue(e.getMessage().contains("Failed to load the prediction model"));
	}
}
