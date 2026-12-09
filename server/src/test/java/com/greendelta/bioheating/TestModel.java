package com.greendelta.bioheating;

import com.greendelta.bioheating.predict.BoostPredictor;
import java.io.File;

/// Provides the trained prediction model for tests. The model is loaded from
/// the classpath, like in the application. Tests that need the real model
/// should be skipped when it is not available:
///
/// ```java
/// assumeTrue(TestModel.isAvailable(), TestModel.MISSING);
/// ```
public final class TestModel {

	/// The source folder of the model in the resources, where the training
	/// writes it; relative to the server folder (the working directory of
	/// Maven).
	public static final File SOURCE_DIR = new File(
		"src/main/resources/com/greendelta/bioheating/predict"
	);

	public static final String MISSING =
		"the prediction model is not available in " + SOURCE_DIR.getPath();

	private static BoostPredictor predictor;

	private TestModel() {}

	public static boolean isAvailable() {
		return get() != null;
	}

	/// Returns the model or `null` if it is not available.
	public static synchronized BoostPredictor get() {
		if (predictor == null) {
			predictor = BoostPredictor.load().orElse(() -> null);
		}
		return predictor;
	}
}
