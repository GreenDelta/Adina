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


## Building from scratch

Adina is a Spring-Boot application. The user interface is built with TypeScript
and React. How to run Adina from source and develop the server and the user
interface is described in [doc/development.md](./doc/development.md). When you
want to build the application from scratch, you also need to train the
prediction model. This is described in [this
document](./server/model-training/README.md).


## Further documentation

In these documents you can find additional information regarding the specific
topics:


## License

Adina is open source software, licensed under the
[Mozilla Public License 2.0](./LICENSE).
