# Phase III: the REST API in a container.
# Stage 1 builds the jar with Maven, so nothing except Docker has to be installed.
# Stage 2 is a small image that only contains Java and the finished jar.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# The cache mount keeps downloaded libraries between builds, so rebuilding is fast.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
# Do not run as root; the database lives in /data (a Docker volume, see docker-compose.yml).
RUN useradd --system --uid 1001 repair && mkdir /data && chown repair /data
COPY --from=build /build/target/repair-order-system-1.0.jar app.jar
USER repair
ENV REPAIR_DB_PATH=/data/repair-shop.db
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
