package com.greendelta.adina.examples;

import com.greendelta.adina.graph.Graph;
import com.greendelta.adina.graph.MinTreeSolution;
import com.greendelta.adina.graph.NetworkTree;
import com.greendelta.adina.graph.SteinerTree;
import com.greendelta.adina.model.Database;
import com.greendelta.adina.model.Project;
import com.greendelta.adina.pipes.PipeConfig;
import com.greendelta.adina.pipes.PipePlanViz;
import org.openlca.commons.Res;

public class PipePlanExample {

	public static void main(String[] args) {
		var db = Database.of("adina")
			.withUser("postgres", "adina")
			.withHost("localhost", 5432)
			.connect();

		try (db) {
			var project = db.getAll(Project.class).getFirst();
			System.out.println("Loaded project: " + project);
			var tree = Graph.buildFrom(project)
				.then(SteinerTree::compute)
				.then(steiner -> new MinTreeSolution(project, steiner).create(db))
				.then(solution -> Res.ok(solution.withTransientIds()))
				.then(NetworkTree::of)
				.orElseThrow();

			var config = PipeConfig.forPlastic().get();
			render(PipePlanViz.toDot(config, tree));
		}
	}

	private static void render(String dot) {
		try {
			var p = new ProcessBuilder(
				"dot",
				"-Tpng",
				"-o",
				"target/tree.png"
			).start();
			try (var os = p.getOutputStream()) {
				os.write(dot.getBytes());
			}
			p.waitFor();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
}
