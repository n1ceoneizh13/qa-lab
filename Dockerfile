# ---------- build ----------
FROM gradle:8.14.3-jdk21 AS build
WORKDIR /home/gradle/project

# Сначала только файлы сборки: слой с зависимостями кешируется между сборками.
COPY --chown=gradle:gradle settings.gradle.kts build.gradle.kts gradle.properties ./
COPY --chown=gradle:gradle gradle ./gradle
COPY --chown=gradle:gradle gradlew gradlew.bat ./
RUN gradle dependencies --no-daemon > /dev/null 2>&1 || true

COPY --chown=gradle:gradle src ./src
RUN gradle bootJar --no-daemon -x test

# ---------- runtime ----------
FROM eclipse-temurin:25-jre-alpine

RUN addgroup -S shop && adduser -S shop -G shop
WORKDIR /app

COPY --from=build /home/gradle/project/build/libs/sweet-shop.jar app.jar
RUN chown -R shop:shop /app
USER shop

ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseContainerSupport -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=40s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
