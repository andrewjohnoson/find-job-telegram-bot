FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /app

COPY ./gradlew .
COPY gradle gradle
COPY build.gradle* settings.gradle ./

RUN chmod +x gradlew
RUN ./gradlew dependencies --no-daemon

COPY src src
RUN ./gradlew bootJar --no-daemon

RUN jar xf build/libs/*-SNAPSHOT.jar BOOT-INF/lib

FROM eclipse-temurin:25-jre-noble
WORKDIR /app

ENV PLAYWRIGHT_BROWSERS_PATH=/ms-playwright

RUN --mount=type=bind,from=build,source=/app/BOOT-INF/lib,target=/libs \
    java -cp "/libs/*" com.microsoft.playwright.CLI \
    install --with-deps chromium

ENV PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1

COPY --from=build /app/build/libs/*-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]