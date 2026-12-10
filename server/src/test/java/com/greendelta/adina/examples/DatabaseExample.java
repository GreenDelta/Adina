package com.greendelta.adina.examples;

import com.greendelta.adina.model.Database;
import com.greendelta.adina.model.Project;

public class DatabaseExample {

	public static void main(String[] args) {
		var db = Database.of("adina")
			.withUser("postgres", "adina")
			.withHost("localhost", 5432)
			.connect();
		try (db) {
			var project = new Project()
				.name("Project 1")
				.description("This is a test project");
			db.insert(project);
			System.out.println("Database connected: " + db);
		}
	}
}
