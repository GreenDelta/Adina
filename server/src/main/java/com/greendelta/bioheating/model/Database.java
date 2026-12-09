package com.greendelta.bioheating.model;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.eclipse.persistence.jpa.PersistenceProvider;
import org.slf4j.LoggerFactory;

public class Database implements AutoCloseable {

	private final HikariDataSource pool;
	private final EntityManagerFactory entityFactory;

	public static Config of(String name) {
		return new Config(name);
	}

	private Database(Config config) {
		// create the connection pool
		var poolConf = new HikariConfig();
		poolConf.setJdbcUrl(config.url());
		poolConf.setUsername(config.user);
		poolConf.setPassword(config.password);
		pool = new HikariDataSource(poolConf);
		createSchemaIfEmpty();

		// create the JPA persistence manager
		var jpaConfig = new HashMap<>();
		jpaConfig.put("jakarta.persistence.nonJtaDataSource", pool);
		jpaConfig.put("eclipselink.target-database", "PostgreSQL");
		entityFactory = new PersistenceProvider().createEntityManagerFactory(
			"bio-heating",
			jpaConfig
		);
	}

	/// Creates the tables from `schema.sql` when the database does not contain
	/// them yet. The schema is executed in a single transaction, so that the
	/// tables are created completely or not at all. An existing schema is not
	/// updated: after a change of the schema, the database needs to be reset.
	private void createSchemaIfEmpty() {
		try (var con = pool.getConnection()) {
			var tables = con.getMetaData()
				.getTables(null, null, "tbl_sequences", new String[]{"TABLE"});
			try (tables) {
				if (tables.next())
					return;
			}
			var log = LoggerFactory.getLogger(getClass());
			log.info("create the database schema");
			con.setAutoCommit(false);
			try (var stmt = con.createStatement()) {
				stmt.execute(readSchema());
				con.commit();
			} catch (Exception e) {
				con.rollback();
				throw e;
			}
		} catch (Exception e) {
			pool.close();
			throw new IllegalStateException("Failed to create the database schema", e);
		}
	}

	private static String readSchema() throws IOException {
		try (var in = Database.class.getResourceAsStream("schema.sql")) {
			if (in == null)
				throw new IOException("schema.sql not found");
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	public <T extends BaseEntity> T getForId(Class<T> type, long id) {
		try (var em = entityFactory.createEntityManager()) {
			return em.find(type, id);
		}
	}

	public <T extends BaseEntity> List<T> getAll(Class<T> type) {
		try (var em = entityFactory.createEntityManager()) {
			var q = em.createQuery(
				"SELECT e FROM " + type.getSimpleName() + " e",
				type
			);
			return q.getResultList();
		}
	}

	public <T extends BaseEntity> T insert(T entity) {
		withTransaction(em -> em.persist(entity));
		return entity;
	}

	public <T extends BaseEntity> T update(T entity) {
		var ref = new AtomicReference<>(entity);
		withTransaction(em -> ref.set(em.merge(entity)));
		return ref.get();
	}

	public <T extends BaseEntity> void delete(T entity) {
		withTransaction(em -> {
			var e = em.contains(entity) ? entity : em.merge(entity);
			em.remove(e);
		});
	}

	private void withTransaction(Consumer<EntityManager> fn) {
		try (var em = entityFactory.createEntityManager()) {
			try {
				em.getTransaction().begin();
				fn.accept(em);
				em.getTransaction().commit();
			} catch (Exception e) {
				var transaction = em.getTransaction();
				if (transaction.isActive()) {
					transaction.rollback();
				}
				throw e;
			}
		}
	}

	@Override
	public void close() {
		pool.close();
	}

	public static class Config {

		private final String database;
		private String user = "postgres";
		private String password = "password";
		private String host = "localhost";
		private int port = 5432;

		private Config(String database) {
			this.database = Objects.requireNonNull(database);
		}

		public Config withUser(String user, String password) {
			this.user = Objects.requireNonNull(user);
			this.password = Objects.requireNonNull(password);
			return this;
		}

		public Config withHost(String host, int port) {
			this.host = Objects.requireNonNull(host);
			this.port = port;
			return this;
		}

		private String url() {
			return "jdbc:postgresql://" + host + ":" + port + "/" + database;
		}

		public Database connect() {
			return new Database(this);
		}
	}
}
