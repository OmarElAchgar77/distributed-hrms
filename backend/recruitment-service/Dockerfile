FROM eclipse-temurin:21-jre

WORKDIR /app

RUN useradd --system --uid 10001 appuser \
    && mkdir -p /app/uploads \
    && chown appuser /app/uploads

COPY target/recruitment-service-0.0.1-SNAPSHOT.jar app.jar

ENV UPLOAD_DIR=/app/uploads

USER appuser

EXPOSE 8083

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
