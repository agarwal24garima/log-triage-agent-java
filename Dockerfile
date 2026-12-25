# Runs the agent behind ADK's dev web server on Cloud Run.
FROM maven:3.9-eclipse-temurin-21
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests compile

CMD mvn -q exec:java \
    -Dexec.mainClass="com.google.adk.web.AdkWebServer" \
    -Dexec.classpathScope="compile" \
    -Dexec.args="--server.port=${PORT:-8080} --adk.agents.source-dir=target"
