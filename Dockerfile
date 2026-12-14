FROM eclipse-temurin:21-jdk-alpine AS builder

WORKDIR /build
COPY TokoCatJavaApp/lib /build/lib
COPY TokoCatJavaApp/src /build/src

RUN mkdir -p /build/out /build/lib && \
    if [ ! -f /build/lib/mysql-connector-j-8.0.33.jar ]; then \
      wget -q -O /build/lib/mysql-connector-j-8.0.33.jar https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar; \
    fi && \
    find /build/src -name "*.java" > /tmp/sources.txt && \
    javac -encoding UTF-8 -cp "/build/lib/*" -d /build/out @/tmp/sources.txt && \
    rm -f /tmp/sources.txt

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app
COPY --from=builder /build/lib /app/lib
COPY --from=builder /build/out /app/out
COPY TokoCatJavaApp/web /app/web

RUN mkdir -p /app/web/assets/uploads && \
    chmod -R a+rX /app && \
    chmod -R 777 /app/web/assets/uploads

ENV PORT=8080
EXPOSE 8080

CMD ["java", "-XX:+UseContainerSupport", "-Xms32m", "-Xmx192m", "-XX:+UseSerialGC", "-cp", "/app/out:/app/lib/*", "com.tokocat.web.TokoCatWebServer"]
