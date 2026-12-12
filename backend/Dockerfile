# syntax=docker/dockerfile:1
# Build context: repository root, so both backend/ and frontend/ are available.
# The Maven build packages ../frontend into the jar under /static
# (see the <resources> section of backend/pom.xml).

FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /workspace

COPY backend/mvnw .
COPY backend/.mvn .mvn
COPY backend/pom.xml .

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw \
    && ./mvnw dependency:go-offline -B

# frontend lives outside backend/, so copy it to the sibling path Maven expects.
COPY frontend /frontend
COPY backend/src src

RUN ./mvnw clean package -DskipTests -B

FROM eclipse-temurin:17-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system appgroup && useradd --system --gid appgroup appuser

COPY --from=build /workspace/target/*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar /app/app.jar"]
