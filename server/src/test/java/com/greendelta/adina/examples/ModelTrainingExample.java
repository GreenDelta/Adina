package com.greendelta.adina.examples;

import com.greendelta.adina.TestModel;
import com.greendelta.adina.predict.Training;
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
