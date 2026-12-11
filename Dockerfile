# syntax=docker/dockerfile:1
# one Dockerfile for both services: docker build --build-arg SERVICE=tracker-service -t tracker-service .
# two stages (FROM ... twice): only the last one becomes the image, the first one only produces files for it

# build stage: Maven and the full JDK, thrown away after the build
FROM maven:3.10.0-eclipse-temurin-27 AS build
ARG SERVICE
WORKDIR /build
COPY . .
# builds only the service and the modules it depends on; tests run in CI, not here (they need Docker themselves)
# the cache mount keeps downloaded dependencies between builds
# jarmode=tools does not start the service, it only unpacks the jar into the folders copied below
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp package -pl ${SERVICE} -am -Dmaven.test.skip=true \
    && cp ${SERVICE}/target/${SERVICE}-*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# runtime stage: only a JRE and the extracted jar
FROM eclipse-temurin:21-jre-alpine
# fixed numeric id: Kubernetes can only check runAsNonRoot with a number; above 10000 it matches no user of the host
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app
USER 10001:10001
WORKDIR /application
# layers ordered from rarely to often changed, so a code change only replaces the last layer
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
# runs when the container starts, not during the build; heap relative to the container memory limit
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "application.jar"]
