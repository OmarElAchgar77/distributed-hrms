FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --uid 10001 appuser \
    && mkdir -p /app/uploads \
    && chown appuser /app/uploads

COPY target/employee-service-0.0.1-SNAPSHOT.jar app.jar

USER appuser

EXPOSE 8081

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
