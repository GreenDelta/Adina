# Adina

Adina estimates the heat demand of buildings and helps to draft local heating
networks. It was developed in the
[BIOHEATING](https://biogas.fnr.de/projektfoerderung/ausgewaehlte-projekte/projekte/bioheating-tool-fuer-standortspezifische-waermekonzepte)
project. Adina is a web application with the following features:

+ import of building data from CityGML and Excel files
+ import of street data from OpenStreetMap
+ a machine learning model for predicting the heat demand and peak load of
  buildings
+ an interactive map for editing buildings and streets
+ calculation of the heating network layout, with export to Excel and to
  [Sophena](https://github.com/GreenDelta/Sophena) for detailed planning

![](./tool.png)


## Quick start

Adina is distributed as a Docker image and runs together with a PostgreSQL
database:

```bash
cd docker
cp .env.example .env      # set the password of the first admin in .env
docker compose pull       # or build the image: docker compose build
docker compose up -d
```

Then open http://localhost:3000 and log in as `admin`. How to build and
publish the image, install it on a server, and set up HTTPS is described in
[docker/README.md](./docker/README.md).


## Configuration

Adina is configured with the file `docker/.env`. The template
[.env.example](./docker/.env.example) contains all parameters with their
default values and descriptions. The essentials:

* **First admin:** on the first start with an empty database, the admin
  `admin` is created with the password `APP_ADMIN_PASSWORD`; without it, the
  application does not start.
* **Database:** `DB_NAME`, `DB_USER`, and `DB_PASSWORD` are used to create the
  database on the first start; the database is only reachable by the
  application.
* **Memory and CPU:** imports, updates, and network calculations run as
  background tasks; `APP_TASKS_MAX_PARALLEL` of them at the same time, each
  calculation with `APP_CALCULATION_THREADS` threads. `APP_MEMORY_LIMIT` is
  the memory of the application.
* **User limits:** an admin assigns each user a type (starter, advanced,
  professional) that limits the number of connected buildings, projects, and
  the upload size (`APP_LIMITS_*`). Admins have no limits.

Independent of the configuration, an upload can have at most 1 GB, a user can
have only one waiting or running task at a time, and the buildings of a
project can cover at most 10 km × 10 km.

### Sizing a server

The server logs a line for each finished task with its waiting and running
time:

```
Finished CALCULATION task 6e8a…: ok; waited 0 ms, ran 5312 ms
```

To find a good configuration, run representative projects (e.g. with 100,
1000, and 5000 buildings) one after another and in parallel, and compare these
times with the CPU and memory usage (`docker stats`). A rough estimate is then:

* CPU cores: parallel tasks × threads per calculation
* memory: base memory of the server + parallel tasks × memory of a large task

With the log level `DEBUG` for the tasks (see `.env.example`), the server also
logs the number of waiting tasks and the used memory.


## Development

How to run Adina from source and develop the server and the user interface is
described in [doc/development.md](./doc/development.md). Further documents:

* [model training](./server/model-training/README.md): training and
  validating the prediction model
* [Excel format](./doc/Excel-Format.md): the format for importing and
  updating building data


## License

Adina is open source software, licensed under the
[Mozilla Public License 2.0](./LICENSE).
