# syntax=docker/dockerfile:1
# ===============================================================
# Dockerfile — Constructora backend (Spring Boot 4.2.0, JDK 25)
# Multi-stage: build (Maven) -> runtime (JRE, usuario no-root)
# Listo para desplegar como Web Service de Render (Docker).
# ===============================================================

# ---------------------------------------------------------------
# Stage 1: build
# ---------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-26 AS builder
WORKDIR /build

# Cachea dependencias: solo se invalidan si cambia el pom
COPY --chmod=755 mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp dependency:go-offline

COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp package -DskipTests

# ---------------------------------------------------------------
# Stage 2: runtime
# ---------------------------------------------------------------
FROM eclipse-temurin:25-jre-alpine AS runtime

# Parches de seguridad del SO (Alpine puede irse atrás de los repositorios).
RUN apk upgrade --no-cache

# Usuario sin privilegios: Render ejecuta el contenedor con este usuario.
RUN addgroup -S app && adduser -S app -G app

WORKDIR /app

# Comodín para no acoplar la imagen a la versión del pom.
COPY --from=builder /build/target/Constructora-*.jar app.jar
RUN chown -R app:app /app

USER app

# Render inyecta PORT (10000 por defecto). Solo se usa como documentación:
# el puerto real se resuelve en el ENTRYPOINT y en el HEALTHCHECK.
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- "http://127.0.0.1:${PORT:-8080}/actuator/health" || exit 1

# --server.port (argumento de línea de comandos) tiene la prioridad más alta en
# Spring Boot: el backend escucha en el puerto que Render asigne en PORT.
# `exec` sustituye el shell para que la señal de apagado llegue a la JVM.
ENTRYPOINT ["sh", "-c", "exec java ${JAVA_OPTS:-} -XX:MaxRAMPercentage=75 -jar /app/app.jar --server.port=${PORT:-8080}"]
