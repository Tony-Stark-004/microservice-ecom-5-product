# syntax=docker/dockerfile:1.7

##
## Build stage
##
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

# Cache dependencies
COPY pom.xml ./
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

# Copy source
COPY src ./src

# Build jar
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp clean package -DskipTests


##
## Runtime stage
##
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

# Minimal packages + non-root user
RUN apt-get update \
  && apt-get install -y --no-install-recommends curl ca-certificates \
  && groupadd --system spring \
  && useradd --system --gid spring spring \
  && rm -rf /var/lib/apt/lists/*

# Copy built jar (Maven names it product-0.0.1-SNAPSHOT.jar, so use wildcard)
COPY --from=build /workspace/target/product-*.jar /app/app.jar

# Port
EXPOSE 8081

# JVM tuning
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=25.0"

# Healthcheck — checks that the app port is responding
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD curl -fsS http://localhost:8081/actuator/health | grep '"status":"UP"' || exit 1

# Log directory writable by the non-root user
RUN mkdir -p /var/log/services && chown spring:spring /var/log/services

# Security
USER spring:spring

# Run app
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar /app/app.jar"]