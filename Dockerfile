FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /app/backend
COPY backend/ ./
RUN mvn -B -DskipTests package dependency:copy-dependencies

FROM eclipse-temurin:17-jre
WORKDIR /app/backend
COPY --from=build /app/backend/target/classes ./target/classes
COPY --from=build /app/backend/target/dependency ./target/dependency
COPY backend/results.tsv ./results.tsv
COPY frontend/ /app/frontend/
CMD ["java", "-cp", "target/classes:target/dependency/*", "Server"]
