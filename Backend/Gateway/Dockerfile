FROM eclipse-temurin:21-jre
EXPOSE 8085
ADD target/Gateway-0.0.1-SNAPSHOT.jar gateway.jar
ENTRYPOINT ["java", "-jar", "gateway.jar"]
