# Docker setup

The application runs in two containers: the official `postgres:18` image for
the database and the image `bioheating-app` with the application server, which
we build. The application creates the database schema when it connects to the
empty database for the first time.

To build the application image and export it as compressed tarball to
`docker/images/`, use the `docker-all` command:

```bash
dart run docker/build.dart docker-all
```

For running only the database during development, use
`docker-compose.db-dev.yaml` (it contains additional details in its comments).


## Building the application image

To build only the application image, use the `docker-app` command:

```bash
dart run docker/build.dart docker-app
```

This will build the UI, the server, and then the Docker image `bioheating-app`.
Use docker-compose to run both services with proper configuration. Run these
commands from the `docker/` directory:

```bash
cd docker

# Start everything
docker compose up

# OR: add the -d flag to run it in detached mode
docker compose up -d

# To stop (if run in detached mode)
docker compose down
```

The `docker-compose.yml` file automatically configures:

- Required environment variables for the database
- Volume mapping for PostgreSQL data (`./data/db`)
- Volume mapping for the application data directory (`./data/app`), which
  contains the temporary files of uploads (`uploads/`)
- Proper service dependencies and health checks
- `network_mode: host` to allow the containers to communicate easily


### External Deployment (Server)

To deploy to a remote server run `dart run docker/build.dart docker-all`
locally. The prediction model is packaged into the application image, so it
must be trained first (see `server/model-training/README.md`). Copy these files
to your server:

+ `docker/images/bioheating-app.tar.gz`
+ `docker/docker-compose.yaml`

Then, on the server:

```bash
# Decompress and load the image
gunzip bioheating-app.tar.gz
docker load < bioheating-app.tar

# Start the application
docker compose up -d
```

When you run `docker compose up`, the `data/db` and `data/app/uploads` folders
will be created automatically if they don't exist. When uploading a new version,
you do not need to delete the `data/` folder. Keeping it ensures your database
and uploaded files persist across updates. Only delete the `data/` folder if you
want to wipe the database and start with a clean installation. Note that you may
need `sudo` to delete these folders as Docker creates them with root
permissions.

### CPU and memory settings

The CPU and memory usage of the application is configured in the
`bioheating-app` service of the `docker-compose.yaml`: the parallel tasks and
calculation threads as environment variables (`APP_TASKS_*`,
`APP_CALCULATION_THREADS`), the heap size with `-Xmx` in `JAVA_TOOL_OPTIONS`,
and the memory limit of the container with `mem_limit`. The meaning of these
settings and how to size a server is described in the section [Scaling the
server](../README.md#scaling-the-server) of the main README. After changing
them, restart the application with `docker compose up -d`.

To check the task times and the resource usage:

```bash
docker logs bioheating-app 2>&1 | grep "Finished .* task"
docker stats
```
