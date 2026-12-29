FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/target/formcraft-backend-0.0.1-SNAPSHOT.jar /app/app.jar
ENV UPLOAD_DIR=/tmp/uploads
EXPOSE 80

CMD ["sh", "-c", "PROFILE_ARG=''; if [ -z \"$DB_URL\" ]; then PROFILE_ARG='-Dspring.profiles.active=demo'; fi; exec java -Dserver.port=${PORT:-80} $PROFILE_ARG -jar /app/app.jar"]
