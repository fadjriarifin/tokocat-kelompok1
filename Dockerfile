FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY TokoCatJavaApp/lib /app/lib
COPY TokoCatJavaApp/src /app/src
COPY TokoCatJavaApp/web /app/web

RUN mkdir -p /app/out /app/web/assets/uploads && \
    find /app/src -name "*.java" > /tmp/sources.txt && \
    javac -encoding UTF-8 -cp "/app/lib/*" -d /app/out @/tmp/sources.txt && \
    rm -f /tmp/sources.txt

ENV PORT=8080
EXPOSE 8080

CMD ["java", "-cp", "/app/out:/app/lib/*", "com.tokocat.web.TokoCatWebServer"]
