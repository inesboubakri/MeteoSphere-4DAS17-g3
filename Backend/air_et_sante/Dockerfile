# 1. construire le .jar : ni Maven ni Java a installer sur le PC
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
# les dependances telechargees sont gardees et partagees entre les services, un par un
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -q -B package -DskipTests

# 2. garder seulement Java et le .jar
FROM eclipse-temurin:21-jre
EXPOSE 8086
COPY --from=build /app/target/air_et_sante-0.0.1-SNAPSHOT.jar air_et_sante.jar
ENTRYPOINT ["java", "-jar", "air_et_sante.jar"]
