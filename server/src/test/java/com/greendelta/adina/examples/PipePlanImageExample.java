package com.greendelta.adina.examples;

import com.greendelta.adina.graph.Graph;
import com.greendelta.adina.graph.MinTreeSolution;
import com.greendelta.adina.graph.SteinerTree;
import com.greendelta.adina.model.Database;
import com.greendelta.adina.model.Project;
import java.nio.file.Files;
import java.nio.file.Path;

public class PipePlanImageExample {

	public static void main(String[] args) {
		var db = Database.of("adina")
			.withUser("postgres", "adina")
			.withHost("localhost", 5432)
			.connect();

		try (db) {
			var project = db.getAll(Project.class).getFirst();
			System.out.println("Loaded project: " + project);

			var solution = Graph.buildFrom(project)
				.then(SteinerTree::compute)
				.then(steiner -> new MinTreeSolution(project, steiner).create(db))
				.orElseThrow();

			Files.write(Path.of("target/pipe-plan.png"), solution.image());
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
