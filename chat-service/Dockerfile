FROM gradle:jdk17-alpine AS build
WORKDIR /app

COPY build.gradle.kts settings.gradle.kts ./
COPY gradle ./gradle

RUN gradle dependencies --no-daemon

COPY src ./src

RUN gradle bootJar --no-daemon

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN apk add --no-cache dumb-init

COPY --from=build /app/build/libs/*.jar app.jar

ENTRYPOINT ["dumb-init", "--"]
CMD ["java", "-jar", "app.jar"]

EXPOSE 8084

HEALTHCHECK --interval=30s --timeout=3s --retries=3 \
  CMD wget -q --spider http://localhost:8084/actuator/health || exit 1