# The BioHeating Tool

This is the server application developed in the [BIOHEATING](https://biogas.fnr.de/projektfoerderung/ausgewaehlte-projekte/projekte/bioheating-tool-fuer-standortspezifische-waermekonzepte) project. It can be used to predict the heat demand for a set of buildings and for drafting a local heat net. A project created with this tool can be then exported to [Sophena](https://github.com/GreenDelta/Sophena) and further edited there. It has the following features (still under development):

+ CityGML import for building data
+ OSM import for street data
+ 1st model for heat demand predictions
+ UI with an interactive map for editing
+ Calculating and exporting the heat net layout

![](./tool.png)


## Running with Docker

The application is distributed as a Docker image that contains everything but the database. How to build, run, publish, and install it is described in the [docker/README.md](./docker/README.md).


## Running from source

First, you need a Postgres database with the settings as defined in the [application.properties](./server/src/main/resources/application.properties). The easiest way is to start one with Docker:

```bash
cd docker
docker compose -f docker-compose.db-dev.yaml up -d
```

The server creates the tables from the [database schema](./server/src/main/resources/com/greendelta/bioheating/model/schema.sql) when it connects to an empty database. An existing schema is not updated, so after a change of the schema, the database needs to be reset (e.g. by deleting `docker/data/db`).

With an empty database, the server also creates the first admin `admin`. Its password is set with the environment variable `APP_ADMIN_PASSWORD`, e.g. `APP_ADMIN_PASSWORD=<password> mvn spring-boot:run` or in the run configuration of the IDE. It is only needed for this first start.

The trained prediction model is packaged into the server: the [model training](./server/model-training/README.md) writes it into the server resources, and it is not under version control. Thus, train the model first; the server does not start without it.

The server writes temporary files of uploads and exports into the data directory that is set by the property `app.data-dir` or the environment variable `APP_DATA_DIR` (default: `./app`, relative to the folder from which the server is started).

The back-end is a SpringBoot application and is located in the `server` folder. You can just run the `App` in your favourite IDE (with `server` as working directory) or from the command line:

```bash
cd server
mvn spring-boot:run
```

XGBoost loads a native library, which needs the JVM option `--enable-native-access=ALL-UNNAMED`; without it, the JVM prints a warning. Maven (`spring-boot:run`, `test`) and the packaged JAR set this option via the `pom.xml`. When you run the `App` or tests directly in an IDE, add it to the VM options of the run configuration.

The user interface is built with TypeScript, React, and Webpack. The UI source code is located in the `ui/` directory:

```bash
cd ui
npm run dev
```

This runs `webpack watch` mode, which automatically rebuilds the UI when source files change and outputs the built files to `server/static/`. When the server is started from the `server` folder, it serves the UI directly from there, so a reload in the browser shows the changes.

For a production build:

```bash
cd ui
npm run build
```

This runs webpack in production mode and outputs the built files to `server/static/`. The Maven build packages them into the JAR, so build the UI before the server. The JAR then contains the complete application and can be started from any folder:

```bash
cd server
mvn package -DskipTests
java -jar target/bioheating-tool-0.0.1-SNAPSHOT.jar
```


## User types and limits

Each user has a type that is set by an admin in the user management. The type
defines the limits of the user:

* **Connected buildings:** the maximum number of heated buildings that are
  connected to the network. It is checked when a calculation is started.
* **Projects:** the maximum number of projects of the user. It is checked when
  a project is created or copied; existing projects are never removed.
* **Upload size:** the maximum size of the uploaded files of a request. For
  ZIP archives, this is the size of the extracted files.

Users find their type and limits on their account page. Admins have no limits.
The limits are defined in the
[application.properties](./server/src/main/resources/application.properties)
and can be overwritten with environment variables; a change needs a restart of
the server:

| Property                             | Environment variable                 | Default |
|--------------------------------------|--------------------------------------|---------|
| `app.limits.starter.buildings`       | `APP_LIMITS_STARTER_BUILDINGS`       | `50`    |
| `app.limits.starter.projects`        | `APP_LIMITS_STARTER_PROJECTS`        | `5`     |
| `app.limits.starter.upload-mb`       | `APP_LIMITS_STARTER_UPLOAD_MB`       | `20`    |
| `app.limits.advanced.buildings`      | `APP_LIMITS_ADVANCED_BUILDINGS`      | `100`   |
| `app.limits.advanced.projects`       | `APP_LIMITS_ADVANCED_PROJECTS`       | `10`    |
| `app.limits.advanced.upload-mb`      | `APP_LIMITS_ADVANCED_UPLOAD_MB`      | `50`    |
| `app.limits.professional.buildings`  | `APP_LIMITS_PROFESSIONAL_BUILDINGS`  | `500`   |
| `app.limits.professional.projects`   | `APP_LIMITS_PROFESSIONAL_PROJECTS`   | `20`    |
| `app.limits.professional.upload-mb`  | `APP_LIMITS_PROFESSIONAL_UPLOAD_MB`  | `100`   |

The following limits are the same for all users, including admins:

* A single upload request can have at most 1 GB
  (`spring.servlet.multipart.max-request-size`).
* A user can have only one waiting or running background task at a time.
* The area of the buildings of a project can be at most 10 km wide and 10 km
  high. Streets are only fetched from OpenStreetMap for areas within this
  limit.

## Scaling the server

Project imports, data updates, and network calculations can take from a few
seconds to several minutes. They run as background tasks on the server, and
the user interface asks the server every second whether a task is finished.
This section describes how these tasks use CPU and memory and how to configure
them.

### Concepts

* **Parallel tasks:** at most `app.tasks.max-parallel` tasks run at the same
  time. Further tasks wait in a queue and start in the order in which they
  were created. In the user interface, a waiting task looks like a running
  task.
* **Queue capacity:** when `app.tasks.queue-capacity` tasks are already
  waiting, new tasks are rejected and the user gets the message that the
  server is busy. This limit only protects the server from running out of
  memory and should not be reached in normal operation.
* **Threads per calculation:** a network calculation uses its own threads
  (`app.calculation.threads`). Thus, the CPU load of parallel calculations is
  about _parallel tasks × threads per calculation_.
* **Task results:** a finished task keeps its result in memory until the user
  interface fetches it, at most for `app.tasks.retention-minutes`. If the user
  reloads the page, the task still runs to the end and saves its result in the
  database, so that the project or calculation result is available later.

### Parameters

The parameters are defined in the
[application.properties](./server/src/main/resources/application.properties)
and can be overwritten with environment variables (in Docker, in the
`environment` section of the
[docker-compose.yaml](./docker/docker-compose.yaml)):

| Property                      | Environment variable          | Default | Description                                    |
|-------------------------------|-------------------------------|---------|------------------------------------------------|
| `app.tasks.max-parallel`      | `APP_TASKS_MAX_PARALLEL`      | `2`     | the maximum number of tasks that run at once   |
| `app.tasks.queue-capacity`    | `APP_TASKS_QUEUE_CAPACITY`    | `100`   | the maximum number of waiting tasks            |
| `app.tasks.retention-minutes` | `APP_TASKS_RETENTION_MINUTES` | `30`    | how long the results of finished tasks are kept |
| `app.calculation.threads`     | `APP_CALCULATION_THREADS`     | `0`     | the threads of a single network calculation    |

For `app.calculation.threads`, the value `0` means that the number of threads
is derived from the available processors, so that two parallel calculations
can use the full CPU:

| Available processors | Threads per calculation |
|----------------------|-------------------------|
| 1 or 2               | 1                       |
| 3 to 5               | 2                       |
| 6 or more            | half of the processors  |

Note that in a Docker container, the server sees all processors of the host
unless a CPU limit is set for the container (`cpus` in the
`docker-compose.yaml`).

The memory of the server is set with the maximum heap size of the JVM (`-Xmx`,
in Docker in `JAVA_TOOL_OPTIONS`). In Docker, the memory limit of the
container (`mem_limit`) must be larger than the heap size, because the JVM
also needs memory outside of the heap.

### Logging

For each finished task, the server writes a log line with the task type, the
result, the time the task waited in the queue, and the time it ran:

```
Finished CALCULATION task 6e8a…: ok; waited 0 ms, ran 5312 ms
```

For more details, set the log level of the task package to `DEBUG`, either in
the `application.properties` or as environment variable:

```
logging.level.com.greendelta.bioheating.services.tasks=DEBUG
LOGGING_LEVEL_COM_GREENDELTA_BIOHEATING_SERVICES_TASKS=DEBUG
```

The server then also logs the number of running and waiting tasks when a task
starts, and the used heap memory after a task. The heap value is only a rough
indicator: it is a snapshot that also contains memory that is not yet freed by
the garbage collector.

### Sizing a server

To find a good configuration for a server, run representative projects (e.g.
with 100, 1000, and 5000 buildings) one after another and in parallel. Compare
the times in the log with the CPU and memory usage of the server (e.g. with
`docker stats`, `top`, or the task manager). A rough estimate is then:

* CPU cores: parallel tasks × threads per calculation
* memory: base memory of the server + parallel tasks × memory of a large task
