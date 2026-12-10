package com.greendelta.adina;

import com.greendelta.adina.model.Database;

public class Tests {

	private static final Database db = Database.of("adina")
		.withUser("postgres", "adina")
		.connect();

	public static Database db() {
		return db;
	}
}
