FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY TokoCatJavaApp/lib /app/lib
COPY TokoCatJavaApp/src /app/src
COPY TokoCatJavaApp/web /app/web

RUN mkdir -p /app/lib /app/out /app/web/assets/uploads && \
    if [ ! -f /app/lib/mysql-connector-j-8.0.33.jar ]; then \
      wget -q -O /app/lib/mysql-connector-j-8.0.33.jar https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.0.33/mysql-connector-j-8.0.33.jar; \
    fi && \
    find /app/src -name "*.java" > /tmp/sources.txt && \
    javac -encoding UTF-8 -cp "/app/lib/*" -d /app/out @/tmp/sources.txt && \
    rm -f /tmp/sources.txt && \
    chmod -R a+rX /app && \
    chmod -R 777 /app/web/assets/uploads

ENV PORT=8080
EXPOSE 8080

CMD ["java", "-cp", "/app/out:/app/lib/*", "com.tokocat.web.TokoCatWebServer"]
