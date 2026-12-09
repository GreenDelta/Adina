# syntax=docker/dockerfile:1

# Builds the application image from the sources; see docker/README.md. The
# prediction model is not under version control and must be trained before
# (see server/model-training/README.md).

# the UI; webpack writes it to ../server/static
FROM node:22 AS ui
WORKDIR /build/ui
COPY ui/package.json ui/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY ui/ ./
RUN npm run build

# the server JAR with the UI and the prediction model
FROM maven:3.9-eclipse-temurin-25 AS server
WORKDIR /build/server
COPY server/pom.xml ./
COPY server/src ./src
COPY --from=ui /build/server/static ./static
RUN for f in demand-model.ubj peak-model.ubj config.json; do \
      test -f src/main/resources/com/greendelta/bioheating/predict/$f \
      || { echo "the prediction model is missing: $f; train it first"; exit 1; }; \
    done
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -q package -DskipTests && cp target/*.jar /build/app.jar

# the runtime image
FROM eclipse-temurin:25-jre
# links the package in the GitHub Container Registry to the repository, so
# that it gets the access rights of the repository
LABEL org.opencontainers.image.source=https://github.com/GreenDelta/bioheating-tool
# XGBoost needs the OpenMP runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends libgomp1 \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=server /build/app.jar app.jar
# temporary files of uploads and exports
ENV APP_DATA_DIR=/app/data
EXPOSE 3000
CMD ["java", "-jar", "app.jar"]
