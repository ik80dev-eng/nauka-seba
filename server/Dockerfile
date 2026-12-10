# Budowanie z katalogu głównego repozytorium:
#   docker build -f server/Dockerfile -t nauka-server .
# Obraz działa na amd64 (laptop), arm64 i 32-bitowym armv7 (Raspberry Pi OS 32-bit).
# Java 17, bo obrazy Javy 21 nie mają wersji dla 32-bitowego ARM.
# Etap budowania działa zawsze na procesorze budującego ($BUILDPLATFORM): plik .jar jest taki sam dla każdego
# procesora, więc obraz dla malinki (linux/arm/v7) buduje się szybko na laptopie albo w GitHub Actions,
# a pod emulacją idzie tylko krótki etap końcowy.

FROM --platform=$BUILDPLATFORM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY server/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY server/src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:17-jre
LABEL org.opencontainers.image.source="https://github.com/ik80dev-eng/nauka-seba"
WORKDIR /app
RUN useradd --system --uid 10001 nauka && mkdir -p /data /srv/static && chown nauka /data
COPY --from=build /build/target/nauka-server.jar app.jar
# Aplikacje dla ucznia: strona startowa + moduły
COPY index.html /srv/static/index.html
COPY apps /srv/static/apps
ENV DB_PATH=/data/nauka.db
ENV IMAGES_DIR=/data/obrazy
ENV TUTORIALS_DIR=/data/samouczki
ENV KEYS_DIR=/data/klucze
USER nauka
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
