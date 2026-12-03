# Stage 1: Build self-contained shaded JAR with Linux LWJGL natives
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN mkdir -p /build/dist /root/Desktop /build/linux-jars /build/linux-unpack && \
    mvn clean package -DskipTests -Ddesktop.dir=/build/dist && \
    JAR_PATH=$(find /build/dist /root/Desktop /build/target -maxdepth 2 -type f -name "*.jar" ! -name "original-*" | head -n 1) && \
    test -n "$JAR_PATH" && \
    cp "$JAR_PATH" /build/CYBER-QUEST.jar && \
    mvn -q dependency:copy -Dartifact=org.lwjgl:lwjgl:3.3.3:jar:natives-linux -DoutputDirectory=/build/linux-jars && \
    mvn -q dependency:copy -Dartifact=org.lwjgl:lwjgl-glfw:3.3.3:jar:natives-linux -DoutputDirectory=/build/linux-jars && \
    mvn -q dependency:copy -Dartifact=org.lwjgl:lwjgl-opengl:3.3.3:jar:natives-linux -DoutputDirectory=/build/linux-jars && \
    cd /build/linux-unpack && \
    for j in /build/linux-jars/*.jar; do jar xf "$j"; done && \
    jar uf /build/CYBER-QUEST.jar -C /build/linux-unpack linux

# Stage 2: Headless OpenGL + Xvfb + x11vnc + noVNC browser runtime
FROM eclipse-temurin:17-jre
WORKDIR /app

ENV DEBIAN_FRONTEND=noninteractive \
    DISPLAY=:99 \
    LIBGL_ALWAYS_SOFTWARE=1

RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        xvfb \
        x11vnc \
        novnc \
        websockify \
        libgl1 \
        libgl1-mesa-dri \
        libxrandr2 \
        libxinerama1 \
        libxcursor1 \
        libxi6 \
        libxxf86vm1 && \
    rm -rf /var/lib/apt/lists/*

COPY --from=builder /build/CYBER-QUEST.jar /app/CYBER-QUEST.jar

RUN printf '%s\n' \
    '#!/usr/bin/env bash' \
    'set -e' \
    'Xvfb :99 -screen 0 1280x720x24 &' \
    'for i in $(seq 1 30); do [ -S /tmp/.X11-unix/X99 ] && break; sleep 0.2; done' \
    'x11vnc -display :99 -nopw -listen localhost -xkb -forever -quiet &' \
    'websockify --web=/usr/share/novnc 6080 localhost:5900 &' \
    'exec java -jar /app/CYBER-QUEST.jar' \
    > /app/entrypoint.sh && \
    chmod +x /app/entrypoint.sh

EXPOSE 6080

ENTRYPOINT ["/app/entrypoint.sh"]
