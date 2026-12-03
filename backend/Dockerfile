# Imagem da API: build com JDK 21 e execução com JRE 21, usuário sem privilégio.
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
COPY formatador-eclipse.properties dependency-check-suppressions.xml ./
RUN ./mvnw -q -B package -DskipTests -Djacoco.skip=true && mv target/dermacrm-api-*.jar /app.jar

FROM eclipse-temurin:21-jre-alpine
# Pacotes do Alpine com correção de segurança publicada depois da imagem base (Trivy no CI).
RUN apk upgrade --no-cache && addgroup -S app && adduser -S app -G app
USER app
COPY --from=build /app.jar /app/app.jar
EXPOSE 8080 9090
HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=5 \
  CMD wget -qO- http://localhost:9090/actuator/health/readiness | grep -q UP || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
