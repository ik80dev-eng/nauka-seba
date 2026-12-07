# Budowanie z katalogu głównego repozytorium:
#   docker build -f server/Dockerfile -t nauka-server .
# Obraz działa na amd64 (laptop), arm64 i 32-bitowym armv7 (Raspberry Pi OS 32-bit).
# Java 17, bo obrazy Javy 21 nie mają wersji dla 32-bitowego ARM.

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY server/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY server/src src
# materiał (zestawy pytań) z katalogu material/ — pom.xml czyta go z ../material
COPY material /material
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 10001 nauka && mkdir -p /data /srv/static && chown nauka /data
COPY --from=build /build/target/nauka-server.jar app.jar
# Aplikacje dla ucznia: strona startowa + moduły
COPY index.html sw.js manifest.webmanifest /srv/static/
COPY apps /srv/static/apps
ENV DB_PATH=/data/nauka.db
ENV IMAGES_DIR=/data/obrazy
ENV BACKUP_DIR=/data/kopie
USER nauka
VOLUME /data
EXPOSE 8080
# R-55: stan zdrowia bez curla (obraz JRE go nie gwarantuje): zapytanie HTTP przez /dev/tcp w bashu.
# Malinka startuje wolno, stąd długi start-period. Restart „chorego” kontenera robi usługa autoheal z compose.yml.
HEALTHCHECK --interval=60s --timeout=10s --start-period=180s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /api/health HTTP/1.0\\r\\nHost: localhost\\r\\n\\r\\n' >&3 && timeout 5 grep -q '\"ok\"' <&3"]
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
