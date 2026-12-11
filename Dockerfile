FROM dev-registry.nmbtz.com/java:21-alpine
ENV TZ=Africa/Dar_es_Salaam

WORKDIR /home/app

ARG APPUSER=svc_banca
ARG APPGROUP=svc_banca
RUN addgroup -g 1009 -S ${APPGROUP} \
    && adduser -u 1009 -G ${APPGROUP} -S ${APPUSER} \
    && chown -R 1009:1009 /home

USER ${APPUSER}

ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar

EXPOSE 8082

# JVM tuning defaults - Override at runtime
ENV JVM_MAX_RAM_PERCENTAGE=50.0

# exec replaces sh with java as PID 1 — ensures graceful shutdown on SIGTERM
ENTRYPOINT ["sh", "-c", "exec java \
    -XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=${JVM_MAX_RAM_PERCENTAGE} \
    -XX:+ExitOnOutOfMemoryError \
    -Djava.security.egd=file:/dev/./urandom \
    -jar app.jar"]
