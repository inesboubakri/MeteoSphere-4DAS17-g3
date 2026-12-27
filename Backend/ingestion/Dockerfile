FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/ingestion-1.0.0.jar ingestion.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "ingestion.jar"]
