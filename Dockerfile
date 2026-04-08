# ===== Build Stage =====
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -e -DskipTests dependency:go-offline
COPY src ./src
ARG INCLUDE_UI=false
# Use the opt-in Maven profile when INCLUDE_UI is set to true
RUN if [ "$INCLUDE_UI" = "true" ]; then mvn -q -DskipTests -Pwith-ui package; else mvn -q -DskipTests package; fi

# ===== Runtime Stage =====
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=build /workspace/target/currency-exchange-service-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
