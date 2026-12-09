package com.greendelta.bioheating.config;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.greendelta.bioheating.model.ClimateRegion;
import com.greendelta.bioheating.model.Database;
import com.greendelta.bioheating.model.Fuel;
import com.greendelta.bioheating.model.User;
import com.greendelta.bioheating.model.UserType;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.List;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataConfig {

	private Database db;

	@Bean
	public Database database(
		@Value("${db.name}") String name,
		@Value("${db.user:postgres}") String user,
		@Value("${db.password}") String password,
		@Value("${db.host:localhost}") String host,
		@Value("${db.port:5432}") int port,
		@Value("${app.admin-password}") String adminPassword
	) {
		db = Database.of(name)
			.withUser(user, password)
			.withHost(host, port)
			.connect();
		ensureBaseData(db, adminPassword);
		return db;
	}

	@PreDestroy
	public void close() {
		if (db != null) {
			db.close();
		}
	}

	/// When the database has no admin yet, it is a new installation: the first
	/// admin `admin` is created with the configured password, and the base data
	/// are imported. Without a password, the application does not start.
	private void ensureBaseData(Database db, String adminPassword) {
		var log = LoggerFactory.getLogger(getClass());

		log.info("check that there is at least one admin in the database");
		for (var u : db.getAll(User.class)) {
			if (u.isAdmin()) {
				log.info("found admin {}", u.name());
				return;
			}
		}

		if (adminPassword == null || adminPassword.isBlank()) {
			throw new IllegalStateException(
				"The database has no admin yet: set the password of the first admin"
					+ " `admin` with the environment variable APP_ADMIN_PASSWORD"
			);
		}
		log.info("create the first admin `admin`");
		createAdmin(db, adminPassword.strip());

		int regionCount = importClimateRegions(db);
		if (regionCount >= 0) {
			log.info("import {} climate regions", regionCount);
		} else {
			log.error("failed to import climate regions");
		}

		int fuelCount = importFuels(db);
		if (fuelCount >= 0) {
			log.info("import {} fuels", fuelCount);
		} else {
			log.error("failed to import fuels");
		}
	}

	private void createAdmin(Database db, String password) {
		var hash = User.hashPassword(password).orElseThrow();
		var admin = new User()
			.name("admin")
			.fullName("Administrator")
			.password(hash)
			.type(UserType.ADMIN);
		db.insert(admin);
	}

	private int importClimateRegions(Database db) {
		var stream = getClass().getResourceAsStream("climate-regions.json");
		if (stream == null) return -1;

		try (stream) {
			var mapper = new ObjectMapper();
			var typeRef = new TypeReference<List<ClimateRegion>>() {};
			var regions = mapper.readValue(stream, typeRef);
			for (var data : regions) {
				db.insert(data);
			}
			return regions.size();
		} catch (IOException e) {
			LoggerFactory.getLogger(getClass()).error(
				"failed to import climate regions",
				e
			);
			return -1;
		}
	}

	private int importFuels(Database db) {
		var stream = getClass().getResourceAsStream("fuels.json");
		if (stream == null) return -1;

		try (stream) {
			var mapper = new ObjectMapper();
			var typeRef = new TypeReference<List<Fuel>>() {};
			var fuels = mapper.readValue(stream, typeRef);
			for (var data : fuels) {
				db.insert(data);
			}
			return fuels.size();
		} catch (IOException e) {
			LoggerFactory.getLogger(getClass()).error("failed to import fuels", e);
			return -1;
		}
	}
}
