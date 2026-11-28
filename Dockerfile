# ==========================================
# Runtime image
# ==========================================
FROM eclipse-temurin:21-jre

WORKDIR /app

# Configure timezone
ENV TZ=Asia/Kolkata
ENV JAVA_TOOL_OPTIONS="-Duser.timezone=Asia/Kolkata"

# Create a non-root application user
RUN groupadd --system spring && \
    useradd --system --gid spring spring

# Copy the locally built application
COPY target/*.jar app.jar

# Set application ownership
RUN chown spring:spring app.jar

USER spring:spring

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
