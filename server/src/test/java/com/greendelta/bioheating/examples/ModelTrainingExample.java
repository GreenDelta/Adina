package com.greendelta.bioheating.examples;

import com.greendelta.bioheating.TestModel;
import com.greendelta.bioheating.predict.Training;
import java.io.File;

public class ModelTrainingExample {

	public static void main(String[] args) {
		try {
			var dataDir = new File("./model-training/data");
			var models = Training.trainFrom(
				new File(dataDir, "training-data.csv")
			).orElseThrow();

			// the model is written into the resources and packaged into the JAR
			Training.save(models, TestModel.SOURCE_DIR).orElseThrow();

			System.out.println("All done!");
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
