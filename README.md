# MCP Integration Platform

## Team Information

### Team Members

- Bingyi Li (`NOnameavalable`) — Marketplace, MCP kit listing and adding, and desktop UI.
- Zhiyi Zhang (`Zhiyi1214`) — Gateway, persistence, removing from MCP kit, and Usage.
- Mingyang Xu (`Savannah278`) — Signup, API key management, and Account integration.
- Jiaheng Wu (`AaaaRs`) — Login and marketplace search.

[Team Contract](TeamContract.md)

---

## Project Description

### Domain

AI tooling and productivity.

MCP Integration Platform lets users discover MCP servers, organize a personal MCP kit,
and connect an MCP-compatible AI client to that MCP kit through one platform gateway.
Users register an account, log in, and create or revoke credentials used to access their tools.

---

## User Stories

### User Story 1: Signup

As a new user, I want to register with a username, email address, and password so that I can have my own account for managing my MCP kit and API keys.

### User Story 2: Login

As a registered user, I want to log in, so that I can view and manage my own keys and MCP kit.

### User Story 3: Create API Key

As a logged-in user, I want to create an API key so that I can connect an MCP-compatible client to the platform and use the tools in my MCP kit.

### User Story 4: Revoke API Key

As a logged-in user, I want to revoke an API key I own so that it can no longer authorize access when it is leaked or no longer needed.

### User Story 5: Browse Marketplace

As a user, I want to browse the marketplace so that I can see the available MCP servers and inspect their tools before choosing what to add to my MCP kit.

### User Story 6: Search Marketplace

As a user, I want to search server names by keyword so that I can quickly find a specific MCP server without scrolling through the whole marketplace.

### User Story 7: Add to MCP kit

As a logged-in user, I want to add a server from the marketplace to my MCP kit, so that I can call its tools with my key afterwards.

### User Story 8: List MCP kit

As a logged-in user, I want to view my saved MCP kit servers and their tools so that I know what is available through my platform key.

### User Story 9: Remove from MCP kit

As a logged-in user, I want to remove a server from my MCP kit, so that my key can no longer call tools I don't need.

### User Story 10: Invoke Tools

As a user who has configured my API key in an AI agent, I want my AI agent to call the tools in my MCP kit through the platform gateway and get the results back, so that I don't have to connect to each MCP server separately.

### User Story 11: View Usage History

As a signed-in user, I want to see recent tool calls and their usage statistics so that I can check how my MCP tools are being used.

---

## Use Cases

| Use case | Lead |
| --- | --- |
| [1. Signup](docs/use-cases.md#use-case-1-signup) | Mingyang Xu |
| [2. Login](docs/use-cases.md#use-case-2-login) | Jiaheng Wu |
| [3. Create API Key](docs/use-cases.md#use-case-3-create-api-key) | Mingyang Xu |
| [4. Revoke API Key](docs/use-cases.md#use-case-4-revoke-api-key) | Mingyang Xu |
| [5. Load Marketplace Catalog](docs/use-cases.md#use-case-5-load-marketplace-catalog) | Bingyi Li |
| [6. Search Marketplace](docs/use-cases.md#use-case-6-search-marketplace) | Jiaheng Wu |
| [7. Add to MCP kit](docs/use-cases.md#use-case-7-add-to-mcp-kit) | Bingyi Li |
| [8. List MCP kit](docs/use-cases.md#use-case-8-list-mcp-kit) | Bingyi Li |
| [9. Remove from MCP kit](docs/use-cases.md#use-case-9-remove-from-mcp-kit) | Zhiyi Zhang |
| [10. Invoke Tools](docs/use-cases.md#use-case-10-invoke-tools) | Zhiyi Zhang |
| [11. View Usage History](docs/use-cases.md#use-case-11-view-usage-history) | Zhiyi Zhang |

---

## Minimal Viable Product (MVP)

Browse the marketplace, sign in, add a server to your MCP kit, create a key in
Gateway, and call the server’s tools from an MCP-compatible client. Use Usage to
review calls, and revoke the key in Gateway when finished.

| Team member | Representative MVP use case |
| --- | --- |
| Bingyi Li | [7. Add to MCP kit](docs/use-cases.md#use-case-7-add-to-mcp-kit) |
| Zhiyi Zhang | [10. Invoke Tools](docs/use-cases.md#use-case-10-invoke-tools) |
| Mingyang Xu | [1. Signup](docs/use-cases.md#use-case-1-signup) |
| Jiaheng Wu | [2. Login](docs/use-cases.md#use-case-2-login) |

The sidebar **Account** button displays the signed-in user’s name and email.
**Gateway** displays the endpoint and client setup examples. Keep the full API key
from its one-time dialog and save the Key ID for revocation.

## Entities

| Entity | Purpose |
| --- | --- |
| `User` | Account identity, email, and password hash. |
| `ApiKey` | Key owner, verification hash, display prefix, and usage or revocation timestamps. |
| `Mcp` and `McpServer` | Marketplace server metadata and its collection of tools. |
| `Tool` | Callable tool name, description, and input schema. |
| `CallRecord` | Gateway call history, including the tool, key prefix, outcome, and duration. |

An MCP kit is a persisted association between a user and selected MCP servers.

## API Usage

### External MCP server APIs through the MCP Java SDK

**API Name:** Model Context Protocol (MCP), accessed through the official Java SDK.

**Documentation:** [MCP Java SDK client](https://java.sdk.modelcontextprotocol.io/latest/client/)
and [MCP tools specification](https://github.com/modelcontextprotocol/modelcontextprotocol/blob/main/docs/specification/2025-06-18/server/tools.mdx).

**How it is used in the program:** The platform gateway exposes the user's MCP kit to
an MCP-compatible client. `McpSdkToolExecutor` connects to the selected downstream
MCP server over Streamable HTTP, initializes the connection, invokes `tools/call`
with the requested arguments, and returns the result. The gateway's `tools/list`
response uses saved MCP kit/catalog metadata; it is not a live marketplace search API.
This allows clients to use one gateway instead of configuring each server separately.

**Verification status:** `McpSdkToolExecutorTest` and `McpGatewayEndToEndTest` contain
local integration checks using the real SDK against a test downstream server.
The end-to-end test covers initialize, ping, tool listing, tool invocation, unknown
tools, and invalid keys. These fixtures do not prove that a public third-party service
has been successfully called. Before the final demo, record the actual external
server URL, provider documentation, and successful tool/result used by the team.

### Internal persistence HTTP API

**API Name:** The platform's own `/db/*` endpoints.

**How it is used:** Desktop HTTP DAOs call these endpoints to save/load accounts,
create/revoke keys, load the catalog, and manage MCP kit associations. Server-side
SQLite DAOs persist the records. `MCP_INTERNAL_SECRET` protects these internal calls.

**Verification status:** Local HTTP DAO integration checks exercise these endpoints
and SQLite persistence. These are internal application endpoints and should not be
presented as an independent third-party API. Real deployment connectivity must be
verified separately.

---

## Design Diagrams

| Topic | Class diagram | Sequence diagram |
| --- | --- | --- |
| Domain | [Entities](docs/diagrams/entities.md) |  |
| Signup | [Signup classes](docs/diagrams/signup-classes.md) | [Signup](docs/diagrams/signup-sequence.md) |
| API keys | [API key and Gateway classes](docs/diagrams/api-key-classes.md) | [Create API key](docs/diagrams/create-key-sequence.md) · [Revoke API key](docs/diagrams/revoke-key-sequence.md) |

## How to Run

Use JDK 26 and Maven for local development. The minimum JDK version is 23,
which is also the Maven compilation target. The desktop UI uses JavaFX 25.
Run `mvn -version` to check which JDK Maven is using.

```sh
mvn compile
```

### Desktop Client: Connect to the Deployed Server

Run the following command from the project directory in a terminal (macOS/Linux).
Replace the secret placeholder with the value provided privately by the team:

```sh
MCP_GATEWAY_URL=https://project207.zhiyi1214.com \
MCP_INTERNAL_SECRET='<team-provided-secret>' \
mvn javafx:run
```

This starts the JavaFX desktop application and connects its persistence requests to
the deployed gateway. You do not need to start another gateway server for this mode.
The environment variables apply to this command only; use them again on the next launch.
If using an IDE Run configuration instead, configure the same environment variables there.

| Client variable | Purpose |
| --- | --- |
| `MCP_GATEWAY_URL` | Base URL of the server used by the desktop HTTP DAOs. |
| `MCP_INTERNAL_SECRET` | Internal API secret matching the server configuration. |

Without a configured server connection, the window can open, but operations that
require remote storage, such as registration and login, cannot complete.
Use your own test account when testing against the deployed server, as changes persist remotely.
Never commit the real internal secret to the repository or include it in screenshots or PRs.

### Cloud Gateway Server: Run Your Own Instance

This section is for local backend development or deployment. It is not an additional
step when using the deployed server above. To host `/mcp` and the internal `/db/*`
endpoints yourself, choose a secret and run:

```sh
MCP_INTERNAL_SECRET='<your-server-secret>' mvn compile exec:java@gateway
```

To connect the desktop client to this local instance, run the desktop command in a
second terminal with `MCP_GATEWAY_URL=http://localhost:8080` and the same secret.
If you change the server port, update the client URL accordingly.

#### Environment Variables

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `MCP_INTERNAL_SECRET` | Yes | — | Shared secret required by internal `/db/*` endpoints (must match the desktop client's `MCP_INTERNAL_SECRET`). |
| `MCP_GATEWAY_PORT` | No | `8080` | TCP port the HTTP server listens on (`1`–`65535`). |
| `MCP_DB_PATH` | No | `mcp-relay.db` | File path of the SQLite database (tables are initialized automatically on startup). |
| `MCP_GATEWAY_MAX_CONCURRENT` | No | `64` | Maximum concurrent `/mcp` requests before returning `503 Server busy`. |

---

## Tests and Coverage

- `mvn test` runs the test suite and writes the JaCoCo report to `target/site/jacoco/index.html`.
- `mvn verify -Pcoverage` checks for 100% line coverage in the Entity and Use Case packages.
