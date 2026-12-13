FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/ src/
RUN sed -i 's/\r$//' ./mvnw && chmod +x ./mvnw \
    && ./mvnw --batch-mode --no-transfer-progress -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=Asia/Kolkata
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Kolkata"
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system spring \
    && useradd --system --gid spring spring
COPY --from=build --chown=spring:spring /workspace/target/*.jar /app/app.jar
USER spring:spring
EXPOSE 8082
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=6 \
    CMD curl --fail --silent http://localhost:8082/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
