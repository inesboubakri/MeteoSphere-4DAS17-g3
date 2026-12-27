FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/Gateway-0.0.1-SNAPSHOT.jar gateway.jar

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "gateway.jar"]
