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

### User Story 1: Browse Marketplace

As a user, I want to browse the marketplace so that I can see the available MCP servers and inspect their tools before choosing what to add to my MCP kit.

### User Story 2: Add to MCP kit

As a logged-in user, I want to add a server from the marketplace to my MCP kit, so that I can call its tools with my key afterwards.

### User Story 3: Invoke Tools

As a user who has configured my API key in an AI agent, I want my AI agent to call the tools in my MCP kit through the platform gateway and get the results back, so that I don't have to connect to each MCP server separately.

<details>
<summary>Show the other 8 user stories</summary>

### User Story 4: Signup

As a new user, I want to register with a username, email address, and password so that I can have my own account for managing my MCP kit and API keys.

### User Story 5: Login

As a registered user, I want to log in, so that I can view and manage my own keys and MCP kit.

### User Story 6: Create API Key

As a logged-in user, I want to create an API key so that I can connect an MCP-compatible client to the platform and use the tools in my MCP kit.

### User Story 7: Revoke API Key

As a logged-in user, I want to revoke an API key I own so that it can no longer authorize access when it is leaked or no longer needed.

### User Story 8: Search Marketplace

As a user, I want to search server names by keyword so that I can quickly find a specific MCP server without scrolling through the whole marketplace.

### User Story 9: List MCP kit

As a logged-in user, I want to view my saved MCP kit servers and their tools so that I know what is available through my platform key.

### User Story 10: Remove from MCP kit

As a logged-in user, I want to remove a server from my MCP kit, so that my key can no longer call tools I don't need.

### User Story 11: View Usage History

As a signed-in user, I want to see recent tool calls and their usage statistics so that I can check how my MCP tools are being used.

</details>

---

## Use Cases

<details>
<summary>Use Case 1: Load Marketplace Catalog</summary>

- **Related user story:** Browse Marketplace.
- **Lead:** Bingyi Li.
- **Diagrams:** [Class diagram](docs/diagrams/uml/01-load-marketplace-catalog.md) · [Sequence diagram](docs/diagrams/sequence/01-load-marketplace-catalog.md)
- **Primary actor:** A visitor or logged-in user.
- **Goal:** Browse available MCP servers and their tools.
- **Preconditions:** The marketplace page is available.
- **Trigger:** The application loads the marketplace page.
- **Success postconditions:** The available catalog is displayed, or an empty-catalog message is shown.
- **Failure postconditions:** A load failure is shown without reporting that the catalog loaded successfully.

**Main success scenario**

1. The user opens the marketplace.
2. The application requests the available catalog.
3. The system retrieves server descriptions, tool information, and server endpoints.
4. The page displays the catalog for browsing.

**Alternative and failure scenarios**

- **Empty catalog:** The page shows an empty state.
- **Loading fails:** The page displays an error and a Retry button.

</details>

<details>
<summary>Use Case 2: Add to MCP kit</summary>

- **Related user story:** Add to MCP kit.
- **Lead:** Bingyi Li.
- **Diagrams:** [Class diagram](docs/diagrams/uml/02-add-to-mcp-kit.md) · [Sequence diagram](docs/diagrams/sequence/02-add-to-mcp-kit.md)
- **Primary actor:** A logged-in user.
- **Goal:** Save a marketplace server in the personal MCP kit.
- **Preconditions:** The user is logged in and the selected server is in the catalog.
- **Trigger:** The user chooses to add a selected server.
- **Success postconditions:** The server is associated with the user's saved MCP kit.
- **Failure postconditions:** No successful addition is reported if the operation fails.

**Main success scenario**

1. The user selects a marketplace server.
2. The user chooses the add-to-MCP kit action.
3. The system checks that the user and server are available.
4. The system saves the association and displays the result.

**Alternative and failure scenarios**

- **Not logged in:** The user must log in before adding.
- **No server selected or missing records:** The system rejects the request.
- **Already added:** The saved association is not duplicated, and the user is told the server is already in their MCP kit.
- **Storage unavailable:** The system reports failure; it does not report a successful addition.

</details>

<details>
<summary>Use Case 3: Invoke Tools</summary>

- **Related user story:** Invoke Tools.
- **Lead:** Zhiyi Zhang.
- **Diagrams:** [Class diagram](docs/diagrams/uml/03-invoke-tools.md) · [Sequence diagram](docs/diagrams/sequence/03-invoke-tools.md)
- **Primary actor:** A user operating an AI agent.
- **Goal:** Call a tool in the saved MCP kit through the platform gateway.
- **Preconditions:** The AI agent has a valid active platform API key and the gateway is running; for a successful tool call, the requested tool's server is reachable.
- **Trigger:** The AI agent requests the tool list or calls a tool.
- **Success postconditions:** The AI agent receives MCP kit tool information or the downstream tool result. Each routed tool call, successful or not, is recorded in the owner's call history (see Use Case 11).
- **Failure postconditions:** Failed authorization or tool calls return errors instead of a successful result.

**Main success scenario**

1. The user configures the AI agent with the gateway endpoint and their API key.
2. The AI agent connects to the gateway.
3. The gateway validates the key and identifies its owner.
4. The AI agent requests available tools; the gateway returns tools from that owner's MCP kit.
5. The AI agent submits a tool name and arguments.
6. The platform finds the tool in the owner's MCP kit and calls its server.
7. The gateway returns the tool result to the AI agent.

**Alternative and failure scenarios**

- **Missing, invalid, or revoked key:** Access is rejected.
- **Unknown tool or invalid arguments:** The AI agent receives an appropriate error.
- **Malformed or unsupported protocol request:** The AI agent receives a protocol error.
- **Downstream unavailable or timed out:** The AI agent receives a failure response.
- **Empty MCP kit:** The tool list is empty.

</details>

<details>
<summary>Use Case 4: Signup</summary>

- **Related user story:** Signup.
- **Lead:** Mingyang Xu.
- **Diagrams:** [Class diagram](docs/diagrams/uml/04-signup.md) · [Sequence diagram](docs/diagrams/sequence/04-signup.md)
- **Primary actor:** A new user.
- **Goal:** Create a personal account.
- **Preconditions:** The user can access the signup page.
- **Trigger:** The user submits the registration form.
- **Success postconditions:** A new account is saved, the user receives confirmation
  including their username, and the login page is displayed. The user must log in separately.
- **Failure postconditions:** No new account is created by the failed registration;
  existing accounts remain unchanged.

**Main success scenario**

1. The user opens the signup page.
2. The user enters a username, email address, password, and matching confirmation password.
3. The user submits the form.
4. The system accepts the registration information and creates the account.
5. The system shows a personalized account-created toast and opens Login.

**Alternative and failure scenarios**

- **Invalid information:** If the username or password is blank, the email format is
  invalid, or the passwords do not match, the system explains the problem. The user
  can correct the information and submit again.
- **Existing account:** If the username or email is already registered, the system
  rejects the registration and informs the user. Existing accounts are not overwritten.
- **Registration unavailable:** If the account cannot be prepared or saved, the system
  reports failure without displaying a success confirmation. The user can try again.
- **Existing user:** The user can choose the login link instead of registering.

</details>

<details>
<summary>Use Case 5: Login</summary>

- **Related user story:** Login.
- **Lead:** Jiaheng Wu.
- **Diagrams:** [Class diagram](docs/diagrams/uml/05-login.md) · [Sequence diagram](docs/diagrams/sequence/05-login.md)
- **Primary actor:** A registered user.
- **Goal:** Access the account and personal MCP kit.
- **Preconditions:** The user has registered an account and can access the login page.
- **Trigger:** The user submits login details.
- **Success postconditions:** The user is logged in and the application can display their account identity and personal MCP kit.
- **Failure postconditions:** A failed attempt does not establish a new login.

**Main success scenario**

1. The user opens the login page.
2. The user enters their username or email address and password.
3. The user submits the form.
4. The system checks the credentials and establishes the logged-in account.
5. The application opens the requested page (MCP kit, Gateway, or Usage), or Home if no page was requested.

**Alternative and failure scenarios**

- **Unknown account or wrong password:** The system displays an authentication error and allows another attempt.
- **Request unavailable:** The system displays a failure message rather than treating the attempt as a successful login.
- **New user:** The user can choose the signup link instead.

</details>

<details>
<summary>Use Case 6: Create API Key</summary>

- **Related user story:** Create API Key.
- **Lead:** Mingyang Xu.
- **Diagrams:** [Class diagram](docs/diagrams/uml/06-create-api-key.md) · [Sequence diagram](docs/diagrams/sequence/06-create-api-key.md)
- **Primary actor:** A logged-in user.
- **Goal:** Obtain a credential for connecting an MCP-compatible client to the platform.
- **Preconditions:** The user is logged in and can access the API keys section of the Gateway page.
- **Trigger:** The user chooses Create API key.
- **Success postconditions:** A new active key belonging to the user is saved. Its full
  secret is shown once; its ID, identifying prefix, and creation time are displayed.
- **Failure postconditions:** No successful creation is reported and no new secret is
  displayed when preparation or saving fails. Existing keys remain unchanged.

**Main success scenario**

1. The user opens Gateway and finds the API keys section.
2. The user chooses Create API key.
3. The system creates and saves a new active key belonging to that user.
4. The Gateway card shows the new key’s ID, identifying prefix, and creation time.
5. The one-time dialog shows the full API key, the Key ID, and a copyable Claude Code setup command.
6. The user saves the API key for client setup, keeps the Key ID for revocation, and closes the dialog.

**Alternative and failure scenarios**

- **Not logged in:** The app opens Login and returns to Gateway after sign-in.
- **Creation fails:** If a key cannot be prepared or saved, the system shows a
  toast and lets the user try again without revealing a new secret.
- **Secret not saved:** After the user closes the dialog, the full secret cannot be
  retrieved from the Gateway page. The user can create another key if needed.
- **Additional key:** Creating another key does not automatically revoke existing keys.

</details>

<details>
<summary>Use Case 7: Revoke API Key</summary>

- **Related user story:** Revoke API Key.
- **Lead:** Mingyang Xu.
- **Diagrams:** [Class diagram](docs/diagrams/uml/07-revoke-api-key.md) · [Sequence diagram](docs/diagrams/sequence/07-revoke-api-key.md)
- **Primary actor:** A logged-in user.
- **Goal:** Prevent future authorization with a key they own.
- **Preconditions:** The user is logged in, can access the API keys section of the Gateway page, and has
  the ID of the key they want to revoke.
- **Trigger:** The user enters a Key ID and chooses Revoke key.
- **Success postconditions:** The key is revoked, or confirmed as already revoked;
  future authorization attempts with that key are rejected. The Key ID input is cleared.
- **Failure postconditions:** No successful revocation is reported if the operation
  fails; another user's keys are not changed.

**Main success scenario**

1. The user opens Gateway and pastes a saved Key ID into the API keys card.
2. The user chooses Revoke key.
3. The system asks the user to confirm revocation.
4. The user confirms.
5. The system verifies that the key belongs to the user and revokes it.
6. The system shows a confirmation toast and clears the Key ID input.

**Alternative and failure scenarios**

- **Cancelled:** The user cancels confirmation; no revocation is requested.
- **Missing Key ID:** The user must provide a Key ID before submitting.
- **Not logged in:** The app opens Login and returns to Gateway after sign-in.
- **Unavailable key:** If the key does not exist or belongs to another user, the system
  reports that it is unavailable for this account and does not revoke it.
- **Already revoked:** The system informs the user that the key was already revoked.
  It remains revoked.
- **Operation fails:** If the key cannot be loaded or revocation cannot be saved,
  the system displays an error and allows the user to try again.

</details>

<details>
<summary>Use Case 8: Search Marketplace</summary>

- **Related user story:** Search Marketplace.
- **Lead:** Jiaheng Wu.
- **Diagrams:** [Class diagram](docs/diagrams/uml/08-search-marketplace.md) · [Sequence diagram](docs/diagrams/sequence/08-search-marketplace.md)
- **Primary actor:** A visitor or logged-in user.
- **Goal:** Find servers by a keyword in their names.
- **Preconditions:** The catalog is available to search.
- **Trigger:** The user enters a search keyword.
- **Success postconditions:** Matching server names are ranked and the corresponding search results are displayed.
- **Failure postconditions:** A search failure does not add or remove anything from an MCP kit.

**Main success scenario**

1. The user enters a keyword in the marketplace search field.
2. The system compares the keyword with the available server names.
3. The system ranks matching names.
4. The page displays matching results for the user to inspect.

**Alternative and failure scenarios**

- **No matches:** The page shows a no-matches message.
- **Blank keyword:** The page shows the full catalog again.
- **Search fails:** The current Home content remains visible.

</details>

<details>
<summary>Use Case 9: List MCP kit</summary>

- **Related user story:** List MCP kit.
- **Lead:** Bingyi Li.
- **Diagrams:** [Class diagram](docs/diagrams/uml/09-list-mcp-kit.md) · [Sequence diagram](docs/diagrams/sequence/09-list-mcp-kit.md)
- **Primary actor:** A logged-in user.
- **Goal:** See the saved servers and tools in the personal MCP kit.
- **Preconditions:** The user is logged in.
- **Trigger:** The application loads the MCP kit for the logged-in account.
- **Success postconditions:** The user's saved servers and tools are displayed, or an empty-MCP kit message is shown.
- **Failure postconditions:** A failed load is not presented as a successful MCP kit result.

**Main success scenario**

1. The user opens the MCP kit page.
2. The system retrieves that account's saved MCP kit.
3. The page displays its servers and tool information.

**Alternative and failure scenarios**

- **Not logged in:** The app opens Login and returns to MCP kit after sign-in.
- **Empty MCP kit:** The page shows an empty state and offers marketplace navigation.
- **Load failure:** The page displays an error and a Retry button.

</details>

<details>
<summary>Use Case 10: Remove from MCP kit</summary>

- **Related user story:** Remove from MCP kit.
- **Lead:** Zhiyi Zhang.
- **Diagrams:** [Class diagram](docs/diagrams/uml/10-remove-from-mcp-kit.md) · [Sequence diagram](docs/diagrams/sequence/10-remove-from-mcp-kit.md)
- **Primary actor:** A logged-in user.
- **Goal:** Remove an unwanted server from the personal MCP kit.
- **Preconditions:** The user is logged in and has a saved MCP kit.
- **Trigger:** The user requests removal of a server.
- **Success postconditions:** The server association is removed and the updated MCP kit is returned; the server remains in the marketplace.
- **Failure postconditions:** Invalid removal requests do not report success.

**Main success scenario**

1. The user identifies a server in their MCP kit.
2. The user requests removal.
3. The system attempts to remove the association from the signed-in user’s MCP kit.
4. The system returns the updated MCP kit, and the page displays the result.

**Alternative and failure scenarios**

- **Not logged in:** The app opens Login before the user can access MCP kit.
- **Server not in MCP kit:** The system reports that it cannot remove that association.
- **Storage failure:** The operation cannot report successful removal.

</details>

<details>
<summary>Use Case 11: View Usage History</summary>

- **Related user story:** View Usage History.
- **Lead:** Zhiyi Zhang.
- **Diagrams:** [Class diagram](docs/diagrams/uml/11-view-usage-history.md) · [Sequence diagram](docs/diagrams/sequence/11-view-usage-history.md)
- **Primary actor:** A logged-in user.
- **Goal:** Review recent gateway tool calls and their usage statistics.
- **Preconditions:** The user is signed in.
- **Trigger:** The user opens Usage or chooses Refresh.
- **Success postconditions:** The app shows recent calls and usage summaries for the signed-in account.
- **Failure postconditions:** The page shows the load error and allows another refresh.

**Main success scenario**

1. The user opens Usage.
2. The system loads recent gateway calls and summaries for the last 24 hours and 7 days.
3. The page shows the call history, call count, success rate, and average latency.
4. The user switches between Hourly and Daily. The page uses the summaries already loaded.

**Alternative and failure scenarios**

- **Not logged in:** The app opens Login and returns to Usage after sign-in.
- **No calls:** The page shows an empty history.
- **Load fails:** The page displays the error and offers Refresh.

</details>

---

## Minimal Viable Product (MVP)

Browse the marketplace, sign in, add a server to your MCP kit, create a key in
Gateway, and call the server’s tools from an MCP-compatible client. Use Usage to
review calls, and revoke the key in Gateway when finished.

| Team member | Representative MVP use case |
| --- | --- |
| Bingyi Li | 2. Add to MCP kit |
| Zhiyi Zhang | 3. Invoke Tools |
| Mingyang Xu | 4. Signup |
| Jiaheng Wu | 5. Login |

The sidebar **Account** button displays the signed-in user’s name and email.
**Gateway** displays the endpoint and client setup examples. Keep the full API key
from its one-time dialog and save the Key ID for revocation.

## Entities

All entities are in `src/main/java/csc207/mcp/entity`. Getters return the field of the same name.

### `User`

A registered account.

- **Instance variables:** `userId: String`, `username: String`, `email: String`, `passwordHash: String`. All are final and must not be blank.
- **Methods:** `getUserId()`, `getUsername()`, `getEmail()`, `getPasswordHash()`.

### `ApiKey`

A credential that lets an MCP client call the gateway for its owner.

- **Instance variables:** `keyId: String`, `ownerUserId: String`, `keyHash: String`,
  `displayPrefix: String`, `createdAt: Instant`, `lastUsedAt: Instant` (null until used),
  `revokedAt: Instant` (null while active).
- **Methods:**
  - Getters for every field.
  - `isActive(): boolean`: true while the key has not been revoked.
  - `belongsTo(String userId): boolean`: checks ownership.
  - `revoke(Instant at)`: revokes the key. Revoking an already revoked key has no effect.
  - `markUsed(Instant at)`: records a use. It is rejected for a revoked key.

### `Mcp`

A marketplace MCP server and its tools.

- **Instance variables:** `name: String`, `description: String`, `mcpId: String`, `url: String`, `tools: List<Tool>`.
- **Methods:** `getMcpName()`, `getDescription()`, `getMcpId()`, `getUrl()`, `getTools()`.

### `McpServer` (extends `Mcp`)

An MCP server built up tool by tool, as stored in a user's MCP kit.

- **Instance variables:** inherited from `Mcp`. A constructor without an ID generates a random UUID.
- **Methods:**
  - `addTool(Tool tool)`: adds a tool unless one with the same name is already present.
  - `equals` and `hashCode`: compare by `mcpId`.

### `Tool`

A callable tool exposed by an MCP server.

- **Instance variables:** `name: String`, `description: String` (empty if none), `inputSchema: String`.
  A JSON Schema; it defaults to `DEFAULT_INPUT_SCHEMA`, an empty object schema.
- **Methods:**
  - `getName()`, `getDescription()`, `getInputSchema()`.
  - `equals` and `hashCode`: compare by `name`.

### `CallRecord`

One tool call routed through the gateway, used by Usage.

- **Instance variables:** `userId: String`, `keyPrefix: String`, `mcpId: String`, `mcpName: String`,
  `toolName: String`, `startedAt: Instant`, `durationMillis: long` (not negative), `outcome: Outcome`.
- **Nested enum `Outcome`:** values `SUCCESS`, `TOOL_ERROR`, `TIMEOUT`, `UNAVAILABLE`, `INTERNAL_ERROR`.
  `isSuccess()` returns true only for `SUCCESS`.
- **Methods:** getters for every field.

An MCP kit is not a separate entity: it is a persisted association between a user and the MCP servers they selected.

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

**Called successfully:** Yes. `McpSdkToolExecutorTest` and `McpGatewayEndToEndTest`
use the real MCP Java SDK over Streamable HTTP against a downstream MCP server started
by the test. The end-to-end test covers initialize, ping, tool listing, tool invocation,
unknown tools, and invalid keys.

### Internal persistence HTTP API

**API Name:** The platform's own `/db/*` endpoints.

**How it is used:** Desktop HTTP DAOs call these endpoints to save/load accounts,
create/revoke keys, load the catalog, and manage MCP kit associations. Server-side
SQLite DAOs persist the records. `MCP_INTERNAL_SECRET` protects these internal calls.

**Called successfully:** Yes. HTTP DAO integration tests exercise these endpoints and
SQLite persistence. These are the platform's own endpoints and provide data persistence;
the external API is the MCP integration above.

---

## Design Diagrams

| Use case | Class diagram | Sequence diagram |
| --- | --- | --- |
| 1. Load Marketplace Catalog | [Class diagram](docs/diagrams/uml/01-load-marketplace-catalog.md) | [Sequence diagram](docs/diagrams/sequence/01-load-marketplace-catalog.md) |
| 2. Add to MCP kit | [Class diagram](docs/diagrams/uml/02-add-to-mcp-kit.md) | [Sequence diagram](docs/diagrams/sequence/02-add-to-mcp-kit.md) |
| 3. Invoke Tools | [Class diagram](docs/diagrams/uml/03-invoke-tools.md) | [Sequence diagram](docs/diagrams/sequence/03-invoke-tools.md) |
| 4. Signup | [Class diagram](docs/diagrams/uml/04-signup.md) | [Sequence diagram](docs/diagrams/sequence/04-signup.md) |
| 5. Login | [Class diagram](docs/diagrams/uml/05-login.md) | [Sequence diagram](docs/diagrams/sequence/05-login.md) |
| 6. Create API Key | [Class diagram](docs/diagrams/uml/06-create-api-key.md) | [Sequence diagram](docs/diagrams/sequence/06-create-api-key.md) |
| 7. Revoke API Key | [Class diagram](docs/diagrams/uml/07-revoke-api-key.md) | [Sequence diagram](docs/diagrams/sequence/07-revoke-api-key.md) |
| 8. Search Marketplace | [Class diagram](docs/diagrams/uml/08-search-marketplace.md) | [Sequence diagram](docs/diagrams/sequence/08-search-marketplace.md) |
| 9. List MCP kit | [Class diagram](docs/diagrams/uml/09-list-mcp-kit.md) | [Sequence diagram](docs/diagrams/sequence/09-list-mcp-kit.md) |
| 10. Remove from MCP kit | [Class diagram](docs/diagrams/uml/10-remove-from-mcp-kit.md) | [Sequence diagram](docs/diagrams/sequence/10-remove-from-mcp-kit.md) |
| 11. View Usage History | [Class diagram](docs/diagrams/uml/11-view-usage-history.md) | [Sequence diagram](docs/diagrams/sequence/11-view-usage-history.md) |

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
