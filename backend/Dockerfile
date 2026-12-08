# Imagen del backend para el deploy (Render). Ver docs/deploy.md.
# Probarla en tu compu:  docker build -t adoptar-api ./backend

# ---------- Etapa 1: compilar ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Primero solo el pom: mientras no cambien las dependencias, Docker reusa esta capa
# y no las vuelve a descargar en cada deploy
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Etapa 2: ejecutar (imagen liviana, solo el JRE) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# No correr como root dentro del contenedor
RUN useradd --system --uid 1001 adoptar
USER adoptar
# Perfil de producción (application-prod.yml). Los datos de prueba solo se cargan si
# se pide con SPRING_FLYWAY_LOCATIONS (ver render.yaml)
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
# Ajustes para un servidor chico (el plan gratis de Render tiene 512 MB y 0,1 CPU):
#   MaxRAMPercentage=75    usa hasta el 75% de la RAM del contenedor para objetos
#   UseSerialGC            el recolector de basura más liviano, ideal con un solo núcleo
#   TieredStopAtLevel=1    arranca más rápido y usa menos memoria (a costa de algo de velocidad pico)
#   Xss512k                hilos con menos memoria
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-Xss512k", "-jar", "app.jar"]
