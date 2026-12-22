# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl     && rm -rf /var/lib/apt/lists/*     && groupadd --system ostudio && useradd --system --gid ostudio --home-dir /app ostudio
COPY --from=build /workspace/target/ostudio-backend-*.jar /app/ostudio.jar
RUN mkdir -p /app/data/tdb2 && chown -R ostudio:ostudio /app
USER ostudio
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75.0","-jar","/app/ostudio.jar"]
