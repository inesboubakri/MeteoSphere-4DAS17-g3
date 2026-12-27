FROM eclipse-temurin:21-jre
EXPOSE 8082
ADD target/ingestion-1.0.0.jar ingestion.jar
ENTRYPOINT ["java", "-jar", "ingestion.jar"]
