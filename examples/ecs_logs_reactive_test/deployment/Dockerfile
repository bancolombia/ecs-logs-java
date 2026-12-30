FROM eclipse-temurin:25-jdk-alpine
VOLUME /tmp
COPY *.jar ecs_logs_test.jar
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70 -Djava.security.egd=file:/dev/./urandom"
RUN addgroup -S appuser && adduser -S -G appuser appuser
USER appuser
ENTRYPOINT [ "sh", "-c", "java $JAVA_OPTS  -jar ecs_logs_test.jar" ]
