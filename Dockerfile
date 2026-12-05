# Cloud MCP gateway: serves /mcp (MCP clients) and /db/* (desktop client) on one port.

# ---- Build stage: compile main sources and collect runtime dependency jars ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

# Resolve dependencies first so they are cached unless pom.xml changes.
COPY pom.xml .
RUN mvn -q -B dependency:resolve

COPY src ./src
RUN mvn -q -B compile dependency:copy-dependencies -DincludeScope=runtime

# ---- Runtime stage: JRE only (glibc-based; sqlite-jdbc native libs do not run on alpine) ----
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 mcp && mkdir -p /data && chown mcp /data
WORKDIR /app

COPY --from=build /build/target/classes ./classes
COPY --from=build /build/target/dependency ./lib

# MCP_INTERNAL_SECRET is intentionally NOT set here; pass it at runtime.
ENV MCP_GATEWAY_PORT=8080 \
    MCP_DB_PATH=/data/mcp-relay.db

USER mcp
EXPOSE 8080
VOLUME ["/data"]

HEALTHCHECK --interval=30s --timeout=3s --start-period=20s \
    CMD bash -c '</dev/tcp/127.0.0.1/${MCP_GATEWAY_PORT}' || exit 1

ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", \
    "-cp", "/app/classes:/app/lib/*", "csc207.mcp.app.GatewayLauncher"]
