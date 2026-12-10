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
database. If you want to quickly test it locally, you can download this
project and do the following steps:

```bash
cd deploy                 # navigate to the deploy folder
cp .env.example .env      # set the password of the first admin in .env
docker compose pull       # pull or build the image: docker compose build
docker compose up -d
```

Then open http://localhost:3000 and log in as `admin`. You will find all the
configuration options documented in the `.env.example` and `docker-compose.yaml`
file of the `deploy` folder. See also the [README.md](./deploy/README.md) file
in that folder.


## Documentation

* [Installation](./deploy/README.md): installing Adina on a server, the
  configuration, HTTPS, updates, and backups
* [Server sizing](./doc/Server-Sizing.md): the resources a server needs, with
  measurements and an estimate for different numbers of users
* [Development](./doc/Development.md): running Adina from source and developing
  the Spring Boot server and the TypeScript/React user interface
* [Model training](./server/model-training/README.md): training and validating
  the prediction model, which is needed to build Adina from source
* [Release](./doc/Release.md): building, testing, and publishing the Docker
  image
* [Excel format](./doc/Excel-Format.md): the format for importing and updating
  building data


## License

Adina is open source software, licensed under the
[Mozilla Public License 2.0](./LICENSE).
