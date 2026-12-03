FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app
COPY src ./src
RUN mkdir -p out && find src -name "*.java" > sources.txt && javac -encoding UTF-8 -d out @sources.txt

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/out ./out
COPY web ./web
EXPOSE 8080
CMD ["java", "-cp", "out", "com.cqu.chat.web.WebSocketChatServer"]
