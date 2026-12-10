# Release

A release of Adina is the Docker image `ghcr.io/greendelta/adina`. It
contains the server, the user interface, and the prediction model, and is
built from the sources in a multi-stage [Dockerfile](../Dockerfile), so only
Docker is required. The image is published to the GitHub Container Registry
from the command line; this is a separate step after building and testing it.
All commands below are run in the `deploy` folder.

## Preparing

* **Prediction model:** the model is not under version control and is
  packaged into the image. Train it first, see
  [model training](../server/model-training/README.md); the build fails
  without it.
* **Version:** set the version in the [pom.xml](../server/pom.xml) of the
  server. The application shows it on its about page, and it is used as the
  tag of the image.

## Building the image

```bash
docker compose build
```

This builds the image `ghcr.io/greendelta/adina:latest` locally.

## Testing the image

The image is tested locally in the same way as it is installed on a server
(see [deploy/README.md](../deploy/README.md)):

```bash
cp .env.example .env          # once; set the password of the first admin
docker compose up -d          # start; the UI runs on http://localhost:3000
docker compose logs -f app    # show the server log
docker compose down           # stop
```

The database files are stored in `data/db`. To test with an empty database,
stop the application and delete this folder (with `sudo`, as it is created by
Docker).

## Publishing to the GitHub Container Registry

You need a GitHub personal access token (classic) with the scope
`write:packages`. Push the image with the version of the `pom.xml` and as
`latest`:

```bash
echo <token> | docker login ghcr.io -u <github-user> --password-stdin

docker tag ghcr.io/greendelta/adina:latest ghcr.io/greendelta/adina:1.0.0
docker push ghcr.io/greendelta/adina:1.0.0
docker push ghcr.io/greendelta/adina:latest
```

A new package on GitHub is private. Its visibility is changed in the package
settings on GitHub. Note that the image contains the prediction model. With a
label in the Dockerfile, the package is linked to the GitHub repository and
gets its access rights.
