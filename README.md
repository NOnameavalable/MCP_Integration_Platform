# MCP Integration Platform

## Team Information

### Team Members

- Mingyang Xu (GitHub: Savannah278) — Signup, Create API Key, Revoke API Key, and Account page integration.
- Other team members: names and agreed responsibilities to be confirmed by the team.

Use each member's real name here; GitHub usernames identify contribution records.
Use-case leads below are intentionally left unassigned until the team confirms them.

---

## Project Description

### Domain

AI tooling and productivity.

MCP Integration Platform lets users discover MCP servers, organize a personal toolkit,
and connect an MCP-compatible AI client to that toolkit through one platform gateway.
Users register an account, log in, and create or revoke credentials used to access their tools.

---

## User Stories

### User Story 1: Signup

As a new user, I want to register with a username, email address, and password so that I can have my own account for managing my toolkit and API keys.

### User Story 2: Login

As a registered user, I want to log in, so that I can view and manage my own keys and toolkit.

### User Story 3: Create API Key

As a logged-in user, I want to create an API key so that I can connect an MCP-compatible client to the platform and use the tools in my toolkit.

### User Story 4: Revoke API Key

As a logged-in user, I want to revoke an API key I own so that it can no longer authorize access when it is leaked or no longer needed.

### User Story 5: Browse and Search Marketplace

As a user, I want to browse the marketplace and search server names by keyword so that I can find MCP servers and inspect their tools before choosing what to add to my toolkit.

### User Story 6: Add to Toolkit

As a logged-in user, I want to add a server from the marketplace to my toolkit, so that I can call its tools with my key afterwards.

### User Story 7: List Toolkit

As a logged-in user, I want to view my saved toolkit servers and their tools so that I know what is available through my platform key.

### User Story 8: Remove from Toolkit

As a logged-in user, I want to remove a server from my toolkit, so that my key can no longer call tools I don't need.

### User Story 9: Invoke Tools

As a user who has configured my key in Claude Desktop, I want my AI assistant to call the tools in my toolkit through the platform gateway and get the results back, so that I don't have to connect to each MCP server separately.

---

## Use Cases

### Use Case 1: Signup

- **Related user story:** User Story 1.
- **Lead:** To be confirmed.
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
5. The system displays a personalized account-created confirmation and the login page.

**Alternative and failure scenarios**

- **Invalid information:** If the username or password is blank, the email format is
  invalid, or the passwords do not match, the system explains the problem. The user
  can correct the information and submit again.
- **Existing account:** If the username or email is already registered, the system
  rejects the registration and informs the user. Existing accounts are not overwritten.
- **Registration unavailable:** If the account cannot be prepared or saved, the system
  reports failure without displaying a success confirmation. The user can try again.
- **Existing user:** The user can choose the login link instead of registering.

### Use Case 2: Login

- **Related user story:** User Story 2.
- **Lead:** To be confirmed.
- **Primary actor:** A registered user.
- **Goal:** Access the account and personal toolkit.
- **Preconditions:** The user has registered an account and can access the login page.
- **Trigger:** The user submits login details.
- **Success postconditions:** The user is logged in and the application can display their account identity and personal toolkit.
- **Failure postconditions:** A failed attempt does not establish a new login.

**Main success scenario**

1. The user opens the login page.
2. The user enters their username or email address and password.
3. The user submits the form.
4. The system checks the credentials and establishes the logged-in account.
5. The application updates its signed-in navigation and personal content.

**Alternative and failure scenarios**

- **Unknown account or wrong password:** The system displays an authentication error and allows another attempt.
- **Request unavailable:** The system displays a failure message rather than treating the attempt as a successful login.
- **New user:** The user can choose the signup link instead.

### Use Case 3: Create API Key

- **Related user story:** User Story 3.
- **Lead:** To be confirmed.
- **Primary actor:** A logged-in user.
- **Goal:** Obtain a credential for connecting an MCP-compatible client to the platform.
- **Preconditions:** The user is logged in and can access the Account page.
- **Trigger:** The user chooses Create API key.
- **Success postconditions:** A new active key belonging to the user is saved. Its full
  secret is shown once; its ID, identifying prefix, and creation time are displayed.
- **Failure postconditions:** No successful creation is reported and no new secret is
  displayed when preparation or saving fails. Existing keys remain unchanged.

**Main success scenario**

1. The user opens the Account page.
2. The user chooses Create API key.
3. The system creates and saves a new active key belonging to that user.
4. The system displays the full secret in a one-time dialog and tells the user to save it.
5. The user saves the secret for use in an MCP-compatible client and closes the dialog.
6. The Account page shows the latest created key's ID, identifying prefix, and creation time.

**Alternative and failure scenarios**

- **Not logged in:** The user is directed to log in before creating a key.
- **Creation fails:** If a key cannot be prepared or saved, the system displays an
  error and lets the user try again without revealing a new secret.
- **Secret not saved:** After the user closes the dialog, the full secret cannot be
  retrieved from the Account page. The user can create another key if needed.
- **Additional key:** Creating another key does not automatically revoke existing keys.

### Use Case 4: Revoke API Key

- **Related user story:** User Story 4.
- **Lead:** To be confirmed.
- **Primary actor:** A logged-in user.
- **Goal:** Prevent future authorization with a key they own.
- **Preconditions:** The user is logged in, can access the Account page, and has the
  ID of the key they want to revoke.
- **Trigger:** The user enters a Key ID and chooses Revoke key.
- **Success postconditions:** The key is revoked, or confirmed as already revoked;
  future authorization attempts with that key are rejected. The Key ID input is cleared.
- **Failure postconditions:** No successful revocation is reported if the operation
  fails; another user's keys are not changed.

**Main success scenario**

1. The user opens the Account page and enters a saved Key ID.
2. The user chooses Revoke key.
3. The system asks the user to confirm revocation.
4. The user confirms.
5. The system verifies that the key belongs to the user and revokes it.
6. The system displays confirmation and clears the Key ID input.

**Alternative and failure scenarios**

- **Cancelled:** The user cancels confirmation; no revocation is requested.
- **Missing Key ID:** The user must provide a Key ID before submitting.
- **Not logged in:** The user must log in before revoking a key.
- **Unavailable key:** If the key does not exist or belongs to another user, the system
  reports that it is unavailable for this account and does not revoke it.
- **Already revoked:** The system informs the user that the key was already revoked.
  It remains revoked.
- **Operation fails:** If the key cannot be loaded or revocation cannot be saved,
  the system displays an error and allows the user to try again.

### Use Case 5: Load Marketplace Catalog

- **Related user story:** User Story 5.
- **Lead:** To be confirmed.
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
- **Loading fails:** The page displays a loading error.

### Use Case 6: Search Marketplace

- **Related user story:** User Story 5.
- **Lead:** To be confirmed.
- **Primary actor:** A visitor or logged-in user.
- **Goal:** Find servers by a keyword in their names.
- **Preconditions:** The catalog is available to search.
- **Trigger:** The user enters a search keyword.
- **Success postconditions:** Matching server names are ranked and the corresponding search results are displayed.
- **Failure postconditions:** A search failure does not add or remove anything from a toolkit.

**Main success scenario**

1. The user enters a keyword in the marketplace search field.
2. The system compares the keyword with the available server names.
3. The system ranks matching names.
4. The page displays matching results for the user to inspect.

**Alternative and failure scenarios**

- **No matches:** No matching servers are displayed.
- **Blank keyword:** No ranked search request is processed; the user can continue browsing.
- **Search fails:** The system reports a search error.

### Use Case 7: Add to Toolkit

- **Related user story:** User Story 6.
- **Lead:** To be confirmed.
- **Primary actor:** A logged-in user.
- **Goal:** Save a marketplace server in the personal toolkit.
- **Preconditions:** The user is logged in and the selected server is in the catalog.
- **Trigger:** The user chooses to add a selected server.
- **Success postconditions:** The server is associated with the user's saved toolkit.
- **Failure postconditions:** No successful addition is reported if the operation fails.

**Main success scenario**

1. The user selects a marketplace server.
2. The user chooses the add-to-toolkit action.
3. The system checks that the user and server are available.
4. The system saves the association and displays the result.

**Alternative and failure scenarios**

- **Not logged in:** The user must log in before adding.
- **No server selected or missing records:** The system rejects the request.
- **Already added:** The saved association is not duplicated.
- **Storage unavailable:** The system reports failure; it does not report a successful addition.

### Use Case 8: List Toolkit

- **Related user story:** User Story 7.
- **Lead:** To be confirmed.
- **Primary actor:** A logged-in user.
- **Goal:** See the saved servers and tools in the personal toolkit.
- **Preconditions:** The user is logged in.
- **Trigger:** The application loads the toolkit for the logged-in account.
- **Success postconditions:** The user's saved servers and tools are displayed, or an empty-toolkit message is shown.
- **Failure postconditions:** A failed load is not presented as a successful toolkit result.

**Main success scenario**

1. The user opens the toolkit page.
2. The system retrieves that account's saved toolkit.
3. The page displays its servers and tool information.

**Alternative and failure scenarios**

- **Not logged in:** The page offers login rather than loading a personal toolkit.
- **Empty toolkit:** The page shows an empty state and offers marketplace navigation.
- **Load failure:** The page displays an error.

### Use Case 9: Remove from Toolkit

- **Related user story:** User Story 8.
- **Lead:** To be confirmed.
- **Primary actor:** A logged-in user.
- **Goal:** Remove an unwanted server from the personal toolkit.
- **Preconditions:** The user is logged in and has a saved toolkit.
- **Trigger:** The user requests removal of a server.
- **Success postconditions:** The server association is removed and the updated toolkit is returned; the catalog entry remains available to other users.
- **Failure postconditions:** Invalid removal requests do not report success.

**Main success scenario**

1. The user identifies a server in their toolkit.
2. The user requests removal.
3. The system verifies that the user and server exist and that the server is in this toolkit.
4. The system removes the association.
5. The system returns the updated toolkit for display.

**Alternative and failure scenarios**

- **Missing user or server:** The system rejects the request.
- **Server not in toolkit:** The system reports that it cannot remove that association.
- **Storage failure:** The operation cannot report successful removal.

### Use Case 10: Invoke Tools

- **Related user story:** User Story 9.
- **Lead:** To be confirmed.
- **Primary actor:** A user operating an MCP-compatible AI client.
- **Goal:** Call a tool in the saved toolkit through the platform gateway.
- **Preconditions:** The client has a valid active platform API key and the gateway is running; for a successful tool call, the requested tool's server is reachable.
- **Trigger:** The client requests the tool list or calls a tool.
- **Success postconditions:** The client receives toolkit tool information or the downstream tool result.
- **Failure postconditions:** Failed authorization or tool calls return errors instead of a successful result.

**Main success scenario**

1. The user configures the client with the gateway endpoint and their API key.
2. The client connects to the gateway.
3. The gateway validates the key and identifies its owner.
4. The client requests available tools; the gateway returns tools from that owner's toolkit.
5. The client submits a tool name and arguments.
6. The platform finds the tool in the owner's toolkit and calls its server.
7. The gateway returns the tool result to the client.

**Alternative and failure scenarios**

- **Missing, invalid, or revoked key:** Access is rejected.
- **Unknown tool or invalid arguments:** The client receives an appropriate error.
- **Malformed or unsupported protocol request:** The client receives a protocol error.
- **Downstream unavailable or timed out:** The client receives a failure response.
- **Empty toolkit:** The tool list is empty.

---

## Minimal Viable Product (MVP)

| Team Member | MVP Use Case |
|-------------|--------------|
| To be confirmed | Signup |
| To be confirmed | Login |
| To be confirmed | Create API Key |
| To be confirmed | Revoke API Key |
| To be confirmed | Load Marketplace Catalog; Search Marketplace |
| To be confirmed | Add to Toolkit |
| To be confirmed | List Toolkit |
| To be confirmed | Remove from Toolkit |
| To be confirmed | Invoke Tools |

The team should assign at least one substantial MVP use case to each member.
Rows represent use cases, not the number of members.

**Current Account page scope:** Account details, key creation, and revocation using a
saved Key ID. Historical key listing and retrieval of previously shown secrets are
not included in this scope.

---

## Entities

### User

- **Purpose:** A registered account and its personal toolkit.
- **Fields:** `userId`, `username`, `email`, `passwordHash`, `mcpkit`.
- **Methods:** `getUserId()`, `getUsername()`, `getEmail()`, `getPasswordHash()`, `getMcpkit()`.
- **Rules:** Required account fields are nonblank; a toolkit is required. A newly
  constructed account has an empty toolkit. The password hash is not profile output.

### ApiKey

- **Purpose:** A revocable credential record owned by one account.
- **Fields:** `keyId`, `ownerUserId`, `keyHash`, `displayPrefix`, `createdAt`,
  `lastUsedAt`, `revokedAt`.
- **Methods:** Field getters, `isActive()`, `belongsTo(userId)`, `revoke(at)`, `markUsed(at)`.
- **Rules:** Stores a verification hash, not the raw secret. A null revocation time
  denotes an active key. Revocation is idempotent; recorded times cannot precede
  creation, and a revoked key cannot be marked as newly used.

### Mcp

- **Purpose:** Shared marketplace catalog information.
- **Fields:** `name`, `description`, `mcpId`, `url`, `tools`.
- **Methods:** `getMcpName()`, `getDescription()`, `getMcpId()`, `getUrl()`, `getTools()`.

### McpServer

- **Purpose:** A catalog server with a collection of tools; extends `Mcp`.
- **Fields:** Inherits catalog fields from `Mcp`.
- **Methods:** `addTool(tool)`, `removeTool(toolName)`, inherited getters, `equals()`, `hashCode()`.
- **Rules:** Equality is based on server ID.

### Tool

- **Purpose:** A callable capability provided by an MCP server.
- **Fields:** `name`, `description`, `inputSchema`.
- **Methods:** Field getters, `equals()`, `hashCode()`.
- **Rules:** Equality is based on name; a missing input schema uses an empty-object schema.

### Mcpkit

- **Purpose:** The collection of MCP servers selected by one account.
- **Fields:** `userId`, `mcpServers`.
- **Methods:** `addTool(server)`, `removeTool(server)`, `contains(server)`,
  `mcpkitGetter()`, `userIdGetter()`.
- **Rules:** The in-memory collection avoids duplicate servers. Despite the method
  names, `addTool` and `removeTool` operate on servers, not individual tools.

---

## API Usage

### External MCP server APIs through the MCP Java SDK

**API Name:** Model Context Protocol (MCP), accessed through the official Java SDK.

**Documentation:** [MCP Java SDK client](https://java.sdk.modelcontextprotocol.io/latest/client/)
and [MCP tools specification](https://github.com/modelcontextprotocol/modelcontextprotocol/blob/main/docs/specification/2025-06-18/server/tools.mdx).

**How it is used in the program:** The platform gateway exposes the user's toolkit to
an MCP-compatible client. `McpSdkToolExecutor` connects to the selected downstream
MCP server over Streamable HTTP, initializes the connection, invokes `tools/call`
with the requested arguments, and returns the result. The gateway's `tools/list`
response uses saved toolkit/catalog metadata; it is not a live marketplace search API.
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
create/revoke keys, load the catalog, and manage toolkit associations. Server-side
SQLite DAOs persist the records. `MCP_INTERNAL_SECRET` protects these internal calls.

**Verification status:** Local HTTP DAO integration checks exercise these endpoints
and SQLite persistence. These are internal application endpoints and should not be
presented as an independent third-party API. Real deployment connectivity must be
verified separately.

---

## Design Diagrams

### UML Class Diagrams

#### Domain entities

![Domain entities](docs/diagrams/entities.png)

[Open full-size image](docs/diagrams/entities.svg) · [Editable Mermaid source](docs/diagrams/entities.mmd)

#### Signup dependencies

![Signup dependencies](docs/diagrams/signup-classes.png)

[Open full-size image](docs/diagrams/signup-classes.svg) · [Editable Mermaid source](docs/diagrams/signup-classes.mmd)

#### API key and Account dependencies

![API key and Account dependencies](docs/diagrams/api-key-classes.png)

[Open full-size image](docs/diagrams/api-key-classes.svg) · [Editable Mermaid source](docs/diagrams/api-key-classes.mmd)

### Sequence Diagrams

#### Signup sequence

![Signup sequence](docs/diagrams/signup-sequence.png)

[Open full-size image](docs/diagrams/signup-sequence.svg) · [Editable Mermaid source](docs/diagrams/signup-sequence.mmd)

#### Create API key sequence

![Create API key sequence](docs/diagrams/create-key-sequence.png)

[Open full-size image](docs/diagrams/create-key-sequence.svg) · [Editable Mermaid source](docs/diagrams/create-key-sequence.mmd)

#### Revoke API key sequence

![Revoke API key sequence](docs/diagrams/revoke-key-sequence.png)

[Open full-size image](docs/diagrams/revoke-key-sequence.svg) · [Editable Mermaid source](docs/diagrams/revoke-key-sequence.mmd)

Class arrows show source dependencies; sequence arrows show runtime calls.
These diagrams reflect the current working tree and omit unrelated details for readability.

---

## How to Run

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

### Cloud Gateway Server

To start the cloud HTTP server (hosting both `/mcp` for MCP clients and `/db/*` for the desktop client), set `MCP_INTERNAL_SECRET` and run:

```sh
MCP_INTERNAL_SECRET=change-me mvn compile exec:java@gateway
```

#### Environment Variables

| Variable | Required | Default | Description |
| --- | --- | --- | --- |
| `MCP_INTERNAL_SECRET` | Yes | — | Shared secret required by internal `/db/*` endpoints (must match the desktop client's `MCP_INTERNAL_SECRET`). |
| `MCP_GATEWAY_PORT` | No | `8080` | TCP port the HTTP server listens on (`1`–`65535`). |
| `MCP_DB_PATH` | No | `mcp-relay.db` | File path of the SQLite database (tables are initialized automatically on startup). |
| `MCP_GATEWAY_MAX_CONCURRENT` | No | `64` | Maximum concurrent `/mcp` requests before returning `503 Server busy`. |

---

## Notes

- Account profile information comes from the current login session; there is no separate profile-loading use case.
- Signup creates an account and returns to login; it does not automatically log in.
- Multiple keys can belong to one account. Full secrets are shown only at creation.
- Historical key listing and a complete key history UI are future extensions.
- Marketplace search ranks the loaded catalog by server name; it does not query a public search service.
- Some backend use cases may require additional UI integration; their specifications
  describe the operations and are not claims that every button has been demoed.
- Team names, MVP leads, and public-server demo evidence still need team confirmation.
