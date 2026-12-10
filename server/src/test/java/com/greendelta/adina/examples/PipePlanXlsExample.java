package com.greendelta.adina.examples;

import com.greendelta.adina.graph.Graph;
import com.greendelta.adina.graph.MinTreeSolution;
import com.greendelta.adina.graph.NetworkTree;
import com.greendelta.adina.graph.SteinerTree;
import com.greendelta.adina.model.Database;
import com.greendelta.adina.model.Project;
import com.greendelta.adina.pipes.PipeConfig;
import com.greendelta.adina.pipes.PipePlanXls;
import java.nio.file.Files;
import java.nio.file.Path;

public class PipePlanXlsExample {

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

			var tree = NetworkTree.of(solution.withTransientIds()).orElseThrow();
			var config = PipeConfig.forPlastic().get();

			var xlsRes = PipePlanXls.create(config, tree);
			if (xlsRes.isError()) {
				System.err.println("Error: " + xlsRes.error());
				return;
			}

			Files.write(Path.of("target/pipe-plan.xlsx"), xlsRes.value());
			System.out.println(
				"Pipe plan Excel file written to target/pipe-plan.xlsx"
			);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
