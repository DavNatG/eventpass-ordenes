# syntax=docker/dockerfile:1.7
# =====================================================================
# EventPass - MS Órdenes
# Build multi-etapa:
#   1) build   : compila con Maven (dependencias cacheadas en una capa propia)
#   2) layers  : separa el .jar en capas (dependencias / código) para que un
#                cambio de código no invalide la capa de librerías
#   3) runtime : solo JRE 21 sobre Alpine, usuario sin privilegios, healthcheck
# =====================================================================

# ---------- 1) Compilación ----------
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
# Primero solo el pom: si no cambian las dependencias, esta capa se reutiliza
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
# Las pruebas ya se ejecutan en el pipeline CI (etapa test)
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# ---------- 2) Extracción por capas ----------
FROM eclipse-temurin:21-jre-alpine AS layers
WORKDIR /layers
COPY --from=build /workspace/target/app.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination extracted

# ---------- 3) Imagen final ----------
FROM eclipse-temurin:21-jre-alpine
ARG VERSION=dev
LABEL org.opencontainers.image.title="eventpass-ordenes" \
      org.opencontainers.image.description="Aceptación inmediata de la compra y publicación en la cola SQS" \
      org.opencontainers.image.version="${VERSION}"

# Usuario sin privilegios (no se ejecuta como root)
RUN addgroup -S eventpass && adduser -S -G eventpass eventpass
WORKDIR /app

# Capas ordenadas de la menos a la más cambiante
COPY --from=layers --chown=eventpass:eventpass /layers/extracted/dependencies/ ./
COPY --from=layers --chown=eventpass:eventpass /layers/extracted/spring-boot-loader/ ./
COPY --from=layers --chown=eventpass:eventpass /layers/extracted/snapshot-dependencies/ ./
COPY --from=layers --chown=eventpass:eventpass /layers/extracted/application/ ./

USER eventpass
ENV SERVER_PORT=8080 \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=4 \
  CMD wget -qO- http://127.0.0.1:8080/actuator/health/liveness >/dev/null || exit 1

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
