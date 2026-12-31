# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
# Les tests sont lances par la CI, pas pendant la construction de l'image
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 app && mkdir -p data/recordings && chown -R app data
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8037
ENTRYPOINT ["java", "-jar", "app.jar"]
