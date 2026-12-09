# Docker

The application is distributed as a single image, `ghcr.io/greendelta/adina`,
that contains the server, the UI, and the prediction model. It runs together
with the official `postgres:18` image; the application creates the database
schema when it connects to the empty database for the first time. The
[docker-compose.yaml](./docker-compose.yaml) defines both services. All
commands below are run in the `docker` folder.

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
starts only the database on port 5432, see the main README.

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

## The first admin

With an empty database, the application creates the first admin `admin` with
the password from the environment variable `APP_ADMIN_PASSWORD`; without it,
the application does not start. Put it into a file `.env` next to the
`docker-compose.yaml` before the first start:

```
APP_ADMIN_PASSWORD=<password>
```

The password is only used for creating the admin, so the file can be deleted
afterward.

## Installing on a server

Copy the `docker-compose.yaml` to a folder on the server, create the `.env`
file for the first admin (see above), and run in this folder:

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

## CPU and memory settings

The CPU and memory usage is configured in the `app` service of the
`docker-compose.yaml`: the parallel tasks and calculation threads as
environment variables (`APP_TASKS_*`, `APP_CALCULATION_THREADS`), the heap size
with `-Xmx` in `JAVA_TOOL_OPTIONS`, and the memory limit of the container with
`mem_limit`. The meaning of these settings and how to size a server is
described in the section [Scaling the server](../README.md#scaling-the-server)
of the main README. After changing them, run `docker compose up -d`.

To check the task times and the resource usage:

```bash
docker compose logs app | grep "Finished .* task"
docker stats
```
