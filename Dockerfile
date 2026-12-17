# syntax=docker/dockerfile:1

FROM node:lts-alpine AS frontend
WORKDIR /src/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk AS backend
WORKDIR /src/backend
COPY backend/ ./
COPY --from=frontend /src/frontend/dist/frontend/browser/ app/src/main/resources/static/
RUN chmod +x mvnw
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests
RUN java -Djarmode=tools -jar app/target/app-*.jar extract --layers --launcher --destination /extracted

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 vaultkeeper
WORKDIR /app
COPY --from=backend /extracted/dependencies/ ./
COPY --from=backend /extracted/spring-boot-loader/ ./
COPY --from=backend /extracted/snapshot-dependencies/ ./
COPY --from=backend /extracted/application/ ./
USER vaultkeeper
ENV SPRING_PROFILES_ACTIVE=prod
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]