FROM eclipse-temurin:17-jre

WORKDIR /app

COPY target/Eureka-0.0.1-SNAPSHOT.jar eureka.jar

EXPOSE 8761

ENTRYPOINT ["java", "-jar", "eureka.jar"]
