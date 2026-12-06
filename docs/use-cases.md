# Use Cases

[Back to README](../README.md#use-cases)

### Use Case 1: Signup

- **Related user story:** [User Story 1](../README.md#user-story-1-signup).
- **Lead:** Mingyang Xu.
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

### Use Case 2: Login

- **Related user story:** [User Story 2](../README.md#user-story-2-login).
- **Lead:** Jiaheng Wu.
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

### Use Case 3: Create API Key

- **Related user story:** [User Story 3](../README.md#user-story-3-create-api-key).
- **Lead:** Mingyang Xu.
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

### Use Case 4: Revoke API Key

- **Related user story:** [User Story 4](../README.md#user-story-4-revoke-api-key).
- **Lead:** Mingyang Xu.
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

### Use Case 5: Load Marketplace Catalog

- **Related user story:** [User Story 5](../README.md#user-story-5-browse-and-search-marketplace).
- **Lead:** Bingyi Li.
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

### Use Case 6: Search Marketplace

- **Related user story:** [User Story 5](../README.md#user-story-5-browse-and-search-marketplace).
- **Lead:** Jiaheng Wu.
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

### Use Case 7: Add to MCP kit

- **Related user story:** [User Story 6](../README.md#user-story-6-add-to-mcp-kit).
- **Lead:** Bingyi Li.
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

### Use Case 8: List MCP kit

- **Related user story:** [User Story 7](../README.md#user-story-7-list-mcp-kit).
- **Lead:** Bingyi Li.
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

### Use Case 9: Remove from MCP kit

- **Related user story:** [User Story 8](../README.md#user-story-8-remove-from-mcp-kit).
- **Lead:** Zhiyi Zhang.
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

### Use Case 10: Invoke Tools

- **Related user story:** [User Story 9](../README.md#user-story-9-invoke-tools).
- **Lead:** Zhiyi Zhang.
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

### Use Case 11: View Usage History

- **Related user story:** [User Story 10](../README.md#user-story-10-view-usage-history).
- **Lead:** Zhiyi Zhang.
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
