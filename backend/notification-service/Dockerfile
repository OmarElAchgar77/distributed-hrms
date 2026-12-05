FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests

# Étape 2 : Exécution de l'application avec une image JRE 25 légère
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Récupération du fichier .jar généré à l'étape précédente
COPY --from=build /app/target/notification-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8087
ENTRYPOINT ["java", "-jar", "app.jar"]
