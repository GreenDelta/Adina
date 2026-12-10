# Installing Adina on a server

Adina is distributed as the Docker image `ghcr.io/greendelta/adina`, which
contains the server, the user interface, and the prediction model. It runs
together with the official `postgres:18` image. Both services are defined in
the [docker-compose.yaml](./docker-compose.yaml) of this folder, and their
configuration is read from a file `.env` next to it. Docker with Compose 2.24
or newer is required.

## Installation

Copy the `docker-compose.yaml` and the `.env.example` to a folder on the
server, create the `.env` file from the template, and set at least the
password of the first admin, `APP_ADMIN_PASSWORD` (see
[Configuration](#configuration)). Then run in this folder:

```bash
docker login ghcr.io          # only for a private package; scope read:packages
docker compose pull
docker compose up -d
```

The application then runs on port 3000, but it is only reachable from the
server itself; for access from outside, set up a reverse proxy with HTTPS, see
[below](#https-with-a-reverse-proxy). The database files are stored in the
folder `data/db`; the application creates the database schema when it
connects to the empty database for the first time.

Without the registry, the image can also be transferred as a file:

```bash
docker save ghcr.io/greendelta/adina:latest | gzip > adina.tar.gz   # locally
docker load < adina.tar.gz                                        # on the server
docker compose up -d
```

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
  the memory of the application, see
  [Server sizing](../doc/Server-Sizing.md).
* **User limits:** an admin assigns each user a type (starter, advanced,
  professional) that limits the number of connected buildings, projects, and
  the upload size (`APP_LIMITS_*`). Admins have no limits.

Independent of the configuration, an upload can have at most 1 GB, a user can
have only one waiting or running task at a time, and the buildings of a
project can cover at most 10 km × 10 km.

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

## Operation

All commands are run in the folder of the `docker-compose.yaml`.

**Updates:** get the new image and restart the application; the database in
`data/db` is kept:

```bash
docker compose pull
docker compose up -d
```

**Status and logs:**

```bash
docker compose ps             # the state of the services
docker compose logs -f app    # the server log
docker stats                  # the CPU and memory usage
```

Whether the memory and CPU fit the usage is described in
[Server sizing](../doc/Server-Sizing.md).

**Backup:** the database contains all users and projects. It is saved while
the application is running with `pg_dump`; replace `postgres` and
`bioheating` when `DB_USER` and `DB_NAME` are set differently in the `.env`
file:

```bash
docker compose exec -T db pg_dump -U postgres -Fc bioheating > adina-$(date +%F).dump
```

Run this regularly, e.g. daily with cron, and store the dumps on another
machine. Also keep a copy of the `.env` file. A copy of the folder `data/db`
is not a reliable backup while the database is running.

**Restore:** a dump replaces the data of the database. For a new installation,
start only the database first with `docker compose up -d db`.

```bash
docker compose stop app
docker compose exec -T db pg_restore -U postgres -d bioheating --clean --if-exists < adina-2026-12-10.dump
docker compose up -d
```

**Starting with an empty database:** stop the application with
`docker compose down` and delete the folder `data/db` (with `sudo`, as it is
created by Docker). On the next start, the database is created again, which
requires the password of the first admin in the `.env` file.
