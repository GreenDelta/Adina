# Development

Adina consists of a Spring Boot server (`server/`) and a user interface with
TypeScript, React, and Webpack (`ui/`). The server needs Java 25 and Maven,
the user interface Node.js.

## Prerequisites

**Database:** start a PostgreSQL database with Docker:

```bash
cd docker
docker compose -f docker-compose.db-dev.yaml up -d
```

The server creates the tables from the
[database schema](../server/src/main/resources/com/greendelta/bioheating/model/schema.sql)
when it connects to an empty database. An existing schema is not updated, so
after a change of the schema, the database needs to be reset (e.g. by deleting
`docker/data/db`).

**Prediction model:** the model is packaged into the server, but it is not
under version control. Train it first (see the
[model training](../server/model-training/README.md)); the server does not
start without it.

## Running the server

Run the `App` class in the IDE with `server` as working directory, or:

```bash
cd server
mvn spring-boot:run
```

On the first start with an empty database, the password of the first admin
must be set with the environment variable `APP_ADMIN_PASSWORD`, e.g.
`APP_ADMIN_PASSWORD=<password> mvn spring-boot:run`. All parameters of
[.env.example](../docker/.env.example) can be set as environment variables in
the same way.

XGBoost needs the JVM option `--enable-native-access=ALL-UNNAMED`. Maven and
the packaged JAR set it via the `pom.xml`; in the IDE, add it to the VM options
of the run configurations of the `App` and the tests.

## Developing the user interface

```bash
cd ui
npm run dev
```

This rebuilds the user interface on every change into `server/static/`. The
server serves it from there when it is started from the `server` folder, so a
reload in the browser shows the changes.

## Building the JAR

```bash
cd ui
npm run build
cd ../server
mvn package -DskipTests
java -jar target/bioheating-tool-1.0.0.jar
```

The Maven build packages the user interface from `server/static/` into the
JAR, so it must be built first. The JAR then contains the complete application
and can be started from any folder.
