# MCP Integration Platform

CSC207 project scaffold for an MCP integration platform using Clean Architecture.

## Structure

```text
src/
├── main/
│   ├── java/csc207/mcp/
│   │   ├── app/
│   │   ├── entity/
│   │   ├── use_case/
│   │   ├── interface_adapter/
│   │   └── frameworks_and_drivers/
│   └── resources/
│       └── static/
└── test/
    └── java/csc207/mcp/
        ├── entity/
        ├── use_case/
        ├── interface_adapter/
        └── frameworks_and_drivers/
```

- `app/`: application startup and assembly of concrete implementations.
- `entity/`: core domain objects and business rules.
- `use_case/`: application operations and their input, output, and external-access interfaces.
- `interface_adapter/`: controllers, presenters, and response models.
- `frameworks_and_drivers/`: HTTP server, database access, and MCP client implementations.
- `resources/static/`: HTML, CSS, JavaScript, and other web assets.
- `docs/`: architecture documentation and user stories.

Source dependencies point inward. Entities are independent of outer layers;
use cases depend on entities and inner-layer interfaces. Outer implementations
implement those interfaces, and `app/` wires the application together.

## Development

Use JDK 26 and Maven for local development. The minimum JDK version is 23,
which is also the Maven compilation target. The desktop UI uses JavaFX 25.
Run `mvn -version` to check which JDK Maven is using.

```sh
mvn compile
```

To launch the JavaFX window from the project directory, run:

```sh
mvn javafx:run
```

## Cloud Gateway Server

To start the cloud HTTP server (hosting both `/mcp` for MCP clients and `/db/*` for the desktop client), set `MCP_INTERNAL_SECRET` and run:

```sh
MCP_INTERNAL_SECRET=change-me mvn compile exec:java@gateway
```

### Environment Variables

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `MCP_INTERNAL_SECRET` | Yes | — | Shared secret required by internal `/db/*` endpoints (must match the desktop client's `MCP_INTERNAL_SECRET`). |
| `MCP_GATEWAY_PORT` | No | `8080` | TCP port the HTTP server listens on (`1`–`65535`). |
| `MCP_DB_PATH` | No | `mcp-relay.db` | File path of the SQLite database (tables are initialized automatically on startup). |
| `MCP_GATEWAY_MAX_CONCURRENT` | No | `64` | Maximum concurrent `/mcp` requests before returning `503 Server busy`. |
