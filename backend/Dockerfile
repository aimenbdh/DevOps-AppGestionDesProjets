# Image de l'application Spring Boot "Gestion des projets"
# Le .jar est produit avant par Maven (stage Build de Jenkins ou : mvn clean package -DskipTests)

# Image de base : uniquement le JRE Java 17 (plus legere qu'un JDK complet)
FROM eclipse-temurin:17-jre

LABEL maintainer="Aymen Boudhrioua" \
      description="Backend Spring Boot - Gestion des projets"

WORKDIR /app

# Copie du livrable (contient l'application ET toutes ses dependances : fat jar Spring Boot)
COPY target/*.jar app.jar

# Variables d'environnement par defaut (surchargeables avec -e ou docker-compose)
ENV SERVER_PORT=8080 \
    SPRING_DATASOURCE_URL="jdbc:mysql://mysql:3306/test_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true" \
    SPRING_DATASOURCE_USERNAME=root \
    JAVA_OPTS=""

# Port ecoute par l'application dans le conteneur
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
