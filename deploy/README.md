# Docker

The application is distributed as a single image, `ghcr.io/greendelta/adina`,
that contains the server, the UI, and the prediction model. It runs together
with the official `postgres:18` image; the application creates the database
schema when it connects to the empty database for the first time. The
[docker-compose.yaml](./docker-compose.yaml) defines both services; their
configuration is read from a file `.env` next to it (see
[Configuration](#configuration)). All commands below are run in the `deploy`
folder.

## Building the image

The image is built from the sources in a multi-stage
[Dockerfile](../Dockerfile), so only Docker is required. The prediction model
is not under version control and must be trained first (see
[model training](../server/model-training/README.md)).

```bash
docker compose build
```

## Running locally

```bash
docker compose up -d          # start; the UI runs on http://localhost:3000
docker compose logs -f app    # show the server log
docker compose down           # stop
```

The database files are stored in `data/db` and are kept across updates. To
start with an empty database, stop the application and delete this folder
(with `sudo`, as it is created by Docker). For a new database, the password of
the first admin is required, see below.

For development, [docker-compose.db-dev.yaml](./docker-compose.db-dev.yaml)
starts only the database on port 5432, see
[doc/development.md](../doc/development.md).

## Publishing to the GitHub Container Registry

Publishing is a separate step. You need a GitHub personal access token
(classic) with the scope `write:packages`:

```bash
echo <token> | docker login ghcr.io -u <github-user> --password-stdin

# push the image with the version of the pom.xml and as latest
docker tag ghcr.io/greendelta/adina:latest ghcr.io/greendelta/adina:1.0.0
docker push ghcr.io/greendelta/adina:1.0.0
docker push ghcr.io/greendelta/adina:latest
```

A new package on GitHub is private. Its visibility is changed in the package
settings on GitHub. Note that the image contains the prediction model. With a
label in the Dockerfile, the package is linked to the GitHub repository and
gets its access rights.

## Configuration

The configuration is read from the file `.env` next to the
`docker-compose.yaml`. The template [.env.example](./.env.example) contains all
parameters with their default values and descriptions. The essentials:

* **First admin:** with an empty database, the application creates the first
  admin `admin` with the password `APP_ADMIN_PASSWORD`; without it, the
  application does not start. The password is only used for creating the
  admin, so it can be removed from the `.env` file afterward.
* **Database:** `DB_NAME`, `DB_USER`, and `DB_PASSWORD` are used to create the
  database on the first start; the database is only reachable by the
  application.
* **Memory and CPU:** imports, updates, and network calculations run as
  background tasks; `APP_TASKS_MAX_PARALLEL` of them at the same time, each
  calculation with `APP_CALCULATION_THREADS` threads. `APP_MEMORY_LIMIT` is
  the memory of the application, see [Sizing a server](#sizing-a-server).
* **User limits:** an admin assigns each user a type (starter, advanced,
  professional) that limits the number of connected buildings, projects, and
  the upload size (`APP_LIMITS_*`). Admins have no limits.

Independent of the configuration, an upload can have at most 1 GB, a user can
have only one waiting or running task at a time, and the buildings of a
project can cover at most 10 km × 10 km.

## Installing on a server

Copy the `docker-compose.yaml` and the `.env.example` to a folder on the
server, create the `.env` file from the template, set at least
`APP_ADMIN_PASSWORD`, and run in this folder:

```bash
docker login ghcr.io          # only for a private package; scope read:packages
docker compose pull
docker compose up -d
```

For access from outside, set up a reverse proxy with TLS, see below. To
install an update, run `docker compose pull` and `docker compose up -d` again;
the database in `data/db` is kept.

Without the registry, the image can also be transferred as a file:

```bash
docker save ghcr.io/greendelta/adina:latest | gzip > adina.tar.gz   # locally
docker load < adina.tar.gz                                        # on the server
docker compose up -d
```

## HTTPS with a reverse proxy

The application itself only speaks HTTP and, as configured in the
`docker-compose.yaml`, it is only reachable from the server itself on port
3000. For access from outside, a reverse proxy with TLS on the same server is
put in front of it. An example for Apache, with the modules `proxy`,
`proxy_http`, `headers`, and `ssl` enabled:

```apache
<VirtualHost *:443>
    ServerName adina.example.com

    SSLEngine on
    SSLCertificateFile    /etc/letsencrypt/live/adina.example.com/fullchain.pem
    SSLCertificateKeyFile /etc/letsencrypt/live/adina.example.com/privkey.pem

    ProxyPreserveHost On
    RequestHeader set X-Forwarded-Proto "https"
    ProxyPass        / http://127.0.0.1:3000/
    ProxyPassReverse / http://127.0.0.1:3000/
</VirtualHost>
```

The application evaluates the headers `X-Forwarded-Proto` and
`X-Forwarded-For` of the proxy, e.g. to mark the session cookie as secure.
Apache sets `X-Forwarded-For` itself, but `X-Forwarded-Proto` only with the
`RequestHeader` line above. Uploads can have up to 1 GB, which is also the
default limit of Apache (`LimitRequestBody`, since version 2.4.54). Other
proxies like nginx work as well when they set both headers and allow large
uploads.

## Sizing a server

The server logs a line for each finished task with its waiting and running
time:

```
Finished CALCULATION task 6e8a…: ok; waited 0 ms, ran 5312 ms
```

To find a good configuration, run representative projects (e.g. with 100,
1000, and 5000 buildings) one after another and in parallel, and compare these
times with the CPU and memory usage:

```bash
docker compose logs app | grep "Finished .* task"
docker stats
```

A rough estimate is then:

* CPU cores: parallel tasks × threads per calculation
* memory: base memory of the server + parallel tasks × memory of a large task

With the log level `DEBUG` for the tasks (see `.env.example`), the server also
logs the number of waiting tasks and the used memory.
