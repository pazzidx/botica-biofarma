# ============================================================================
# Botica Biofarma - Backend API (Spring Boot 4.2.0 / Java 17 segun pom.xml)
# Multi-stage: compila con Maven y ejecuta en un JRE Alpine minimo.
# ============================================================================

# ---------- Etapa 1: builder ----------
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /workspace

# El POM va primero para cachear la descarga de dependencias entre builds
COPY pom.xml ./
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests

# ---------- Etapa 2: runtime ----------
FROM eclipse-temurin:17-jre-alpine

# wget para el healthcheck del contenedor (configurado en docker-compose.yml)
RUN apk add --no-cache wget

WORKDIR /app

# Usuario sin privilegios
RUN addgroup -S biofarma && adduser -S biofarma -G biofarma
# Se copia el unico .jar ejecutable generado por spring-boot-maven-plugin
COPY --from=builder --chown=biofarma:biofarma /workspace/target/*.jar app.jar

USER biofarma

EXPOSE 8080

# Memoria acotada para entorno local / Render (plan gratuito ~512 MB)
ENV JAVA_OPTS="-Xmx384m"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
