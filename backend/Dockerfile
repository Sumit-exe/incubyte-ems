FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B package -DskipTests \
    && java -Djarmode=tools -jar target/*.jar extract --destination app \
    && mv app/ems-backend-*.jar app/ems-backend.jar

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /build/app ./
# Tuned for a small instance: 512 MB of memory and a fraction of a CPU.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=50 -XX:+UseSerialGC -XX:TieredStopAtLevel=1"
# Start once without a database to record loaded classes; later starts reuse the archive.
RUN SPRING_DATASOURCE_URL=jdbc:postgresql://unused/unused POSTGRES_USER=unused POSTGRES_PASSWORD=unused \
    APP_CORS_ALLOWED_ORIGINS=http://unused \
    java -XX:ArchiveClassesAtExit=ems.jsa -Dspring.context.exit=onRefresh \
    -Dspring.flyway.enabled=false -Dspring.jpa.hibernate.ddl-auto=none \
    -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -jar ems-backend.jar
RUN adduser -S ems
USER ems
CMD ["java", "-XX:SharedArchiveFile=ems.jsa", "-jar", "ems-backend.jar"]
