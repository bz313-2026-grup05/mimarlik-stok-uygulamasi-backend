# --- Derleme asamasi ---
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY ../../../.mvn .mvn/
COPY ../../../mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline

COPY ../.. ./src
RUN ./mvnw -q -B package -DskipTests

# --- Calistirma asamasi ---
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -jar app.jar --server.port=${PORT:-8080}"]
