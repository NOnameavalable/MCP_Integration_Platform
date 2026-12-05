# Needs Change

Last reviewed: 2026-12-04, against `main` at `9a2a951` (after #94, #96, #97 and #98 were merged).

- **P0**: blocks the main flow or the demo
- **P1**: should be done
- **P2**: nice to have

Each issue appears in one place only. Everything about error messages is in section 1 and is not repeated elsewhere.

## 1. Error messages

### 1.1 Errors are never shown to the user

- [ ] **P0 Home shows a blank page when loading fails.** `HomeContent.showError()` is still a TODO and drops the message it receives. Search failures go through the same method.
- [ ] **P0 Home cannot retry after a failed load.** The catalog loads only once, at startup, so the user has to restart the app. Add a retry button.
- [ ] **P0 The MCP kit page says "Your MCP kit is empty" when loading fails.** `McpkitContent.showError()` is still a TODO and just calls `showEmpty()`, so users think their data is gone.
- [ ] **P0 Adding to the MCP kit fails silently.** `AddToMcpkitPresenter` writes the message into `McpkitViewModel`, but `HomePageBinder` only uses that state to update the "✓ Added" buttons and never shows the message.
- [ ] **P0 Removing from the MCP kit fails silently.** `McpkitPageBinder.renderMcpkit()` shows an error only when the list is empty, which it usually is not after a failed remove.

### 1.2 Errors are wrong or get lost

- [ ] **P1 A successful add can be reported as a failure.** `HomePageBinder.handleAddToMcpkit()` wraps the add and the list refresh in one `try`. If the refresh fails, the user is told the add failed. Handle the two steps separately.
- [ ] **P1 The add-failure message is overwritten immediately.** After a failed add, the list is still refreshed, and `ListMcpkitPresenter` replaces the message with "List mcpkit successful". Keep the result of the last action separate from the list state.
- [ ] **P1 "Already in your MCP kit" is lost.** The DAO returns "This MCP server is already in your MCP kit.", but `AddToMcpkitInteractor` catches every `RuntimeException` and replaces it with "Unable to add…". Handle `IllegalArgumentException` separately.

### 1.3 Wording

- [x] **P1 Login errors.** "You are not a User, please try again" and "Wrong Password" reveal whether an account exists. Use one message: "Incorrect username/email or password." Done (#104).
- [ ] **P1 The remove message is debug text.** `RemoveFromMcpkitPresenter` builds strings like `failed, mcp:null, mcpid:null,user not found or mcp not found`. Replace them with sentences a user can read.
- [ ] **P2 MCP kit list messages.** "Invalid user ID", "Failed to load mcpkit" and "List mcpkit successful" are not written for users and do not match the tone used elsewhere.
- [ ] **P2 Broken text from the rename.** `McpkitContent` reports a missing stylesheet as `"Missing /styles/MCP kit.css"`; the real path is `/styles/mcpkit.css`. Only the message is wrong.
- [ ] **P2 One message style.** Say what happened and what to do next, for example "Unable to load your MCP kit. Please try again."

### 1.4 Inconsistent placement and handling

- [x] **P1 Where errors appear.** Login shows them at the bottom of the form, Signup above the button, and Account at the very bottom of the page, which may need scrolling. Fixed by the notice component in 1.5. Done with toasts (#104).
- [ ] **P1 Two failure styles in presenters.** Most use cases call `prepareFailView(errorMessage)`; List and Remove call `prepareView(...)` with a success flag. Use `prepareFailView` everywhere.
- [ ] **P2 Two failure styles in binders.** Account uses `runAsync(work, failureHandler)`; Home and MCP kit write their own `try/catch` inside `runAsync`. Use `runAsync(work, failureHandler)`.
- [ ] **P2 The same message is written twice.**
  - "Unable to add the MCP server…" in `AddToMcpkitInteractor` and `AddToMcpkitPresenter`
  - "Unable to load marketplace servers…" in `LoadMcpsInteractor` and `LoadMcpsPresenter`
  - "Downstream MCP server unavailable / timed out" in `McpSdkToolExecutor` and `InvokePresenter`
- [ ] **P2 Error types are compared as strings.** A downstream timeout becomes `"504"`, and `InvokeInteractor` compares strings to detect it. Use an enum or a dedicated exception. `InvokeResponse` should store the status code as an `int`.

### 1.5 Shared notice component (decided)

One reusable component shows every message in the app. Styles are defined once, and every page calls the same entry point, for example `notify(ERROR, "...")`. It lives in `frameworks_and_drivers/view`; presenters and view models only provide the message and its type, and the binder decides where it appears.

| Type | Colour and icon | Where | When it goes away | Examples |
|---|---|---|---|---|
| **Success** | Green, ✓ | Toast, bottom right | Disappears after a few seconds | Account created, added to MCP kit, removed, key created |
| **Error** | Red, ! | **Action or network error**: toast<br>**Input error**: banner inside the form | Stays until the user clicks ✕ or Retry | Toast: add failed, remove failed, catalog failed to load (with Retry)<br>Banner: passwords do not match, incorrect username/email or password |
| **Info** | Grey, i | Toast; a banner when it must stay visible | Toasts disappear after a few seconds; banners stay | Key revoked, "Save your API key now. You cannot view it again." |

The only placement rule: **messages about a specific input go in the form; everything else is a toast.**

- [ ] **P1 Build the component.** Three types, two placements (toast and inline banner), optional action button (such as Retry), close button. Toasts stack in the bottom-right corner, newest at the bottom.
- [ ] **P1 Replace the sign-up success dialog.** `SignupContent.showAccountCreated()` opens an unstyled system `Alert`. Instead, go to the login page, show a success toast ("Account created / Welcome, alice. Log in to get started.") and prefill the username. Then delete `showAccountCreated()`.
- [ ] **P1 Move existing messages onto the component.** Login, Signup and Account form errors become banners; the results of add, remove, create key, revoke key and loading become toasts. This also fixes the silent failures in 1.1.
- [ ] **P2 Login page title for new users.** "Welcome back." reads oddly right after signing up; change it or hide it when arriving from sign-up.
- [ ] **P2 Confirm the green.** The red matches the existing Remove button; the success green (`#17B26A` icon, `#ECFDF3` background) is a new colour for the team to approve.

Mock-ups were rendered from a scratch copy; the code has not been changed.

## 2. Architecture

### 2.1 Layers and responsibilities

- [ ] **P0 `/db/*` does not know which user is calling.** Every desktop client shares one `MCP_INTERNAL_SECRET`, and anyone who has it can read or change any user's data. Password hashes are also sent to the client and compared there. Before any public deployment, move login to the server and issue per-user tokens. For a local demo only, at least state this limitation in the README.
- [ ] **P1 `Main` lives in the view layer but wires every dependency.** This makes `view` and `app` depend on each other. Move the wiring into `app`.
- [ ] **P1 The user ID comes from different places.** `AddToMcpkitController` reads it from `Session`; every other controller receives it from the caller. Pick one approach.
- [ ] **P2 `Mcp` and `McpServer` are almost the same entity.** The marketplace uses one and the MCP kit uses the other, and both end up as `McpData`. Consider merging them.

### 2.2 Data that takes the long way round

Rule of thumb: a conversion is worth it if it adds information or separates layers; converting something and then turning it back into the original is a detour. `OutputData → Presenter → Result → view` is the normal flow and stays.

- [x] **P1 Search turns objects into names, then looks the objects up again.** `HomePageBinder` takes the names out of the `McpData` list, sends them to be ranked, then uses `matchCatalogByNames()` to find the `McpData` again. Pass the `McpData` list in and return it ranked.
- [x] **P1 Removing one server sends 5 requests; it could send 1.**
  - `RemoveFromMcpkitInteractor` calls, in order: `userExists` → `getMcpById` → `getMcpkitByUserId` → `removeFromUserMcpkit` → `getMcpkitByUserId`. On the desktop each call is a separate HTTP request, and each waits for the previous one.
  - The first three calls only check whether the server is in the user's MCP kit. If the delete reported whether it removed anything, none of them would be needed. Today it cannot, because the SQLite DAO calls `ps.executeUpdate()` without checking the row count, so deleting 0 rows also counts as success.
  - Combine the delete and the list refresh into one request: `/db/mcpkit/remove` returns `{"removed": true/false, "servers": [...the list after the delete...]}`.
  - The DAO interface keeps a single method, and `userExists` and `getMcpById` go away:
    ```java
    // In the use_case/remove_from_mcpkit package
    record RemoveResult(boolean removed, List<McpServer> mcpkit) {}

    RemoveResult removeFromUserMcpkit(String userId, String mcpId);
    ```
  - The interactor calls it once. If `removed` is false, it returns "This server is not in your MCP kit."; if true, "Removed from your MCP kit." Both include the new list. The server name is no longer available after the delete, so the messages do not mention it.
  - The server deletes and queries on the same database connection, so the returned list always reflects the delete.
  - Files to change: the interface, the SQLite DAO, the gateway's `/db/mcpkit/remove`, the HTTP DAO, the interactor, the presenter messages (fix the debug text from 1.3 at the same time) and the fake DAOs in the tests. Database errors still throw exceptions, so they cannot be confused with "not in your MCP kit".
- [x] **P1 The gateway checks the same API key twice.** `GatewayHandler` calls `authenticate()`, and then `listTools()` / `callTool()` look the key up in the database again. Check it once and pass the user ID on.
- [x] **P2 Creating a key passes `CreateApiKeyOutputData` all the way to the binder.** Keeping the secret out of `Result` is correct and should stay; only change the callback to pass `keyId` and `rawKey`.
- [x] **P2 Nobody reads the two values in `AddToMcpkitOutputData`.** Either use them to update the view or remove them.

### 2.3 Duplicate code

- [ ] **P1 API key hashing is written twice**, in `InvokeInteractor` and `SecureApiKeyCredentials`. If only one changes, newly created keys stop working.
- [ ] **P1 `dispatchToJavaFx()` is copied into 10 presenters**, including the new `ListCallHistoryPresenter`.
- [ ] **P1 MCP JSON conversion.** `toJson` exists in two HTTP handlers and `fromJson` in two HTTP DAOs.
- [ ] **P1 Loading tools from SQLite** is written twice, in `SqliteLoadMcpsDataAccessObject` and `SqliteMcpkitDataAccessObject`.
- [ ] **P2 `LoginViewModel` and `SignupViewModel` are nearly identical.**
- [ ] **P2 The "+ Add / ✓ Added" button logic** exists in both `MarketMcpCard` and `ExpandedMcpCardOverlay`.

### 2.4 Dead code and naming

- [x] **P1 The `Mcpkit` entity is unused.** Removed together with `User.getMcpkit()` (#98).
- [x] **P1 Unused binder constructors and their null checks.** Removed (#98). `HomePageBinder` now has one constructor.
- [ ] **P2 `McpkitPageBinder` still has two constructors.** `Main` uses one; the other is used only by the two preview tests. Decide whether the tests can use the main one.
- [x] **P2 Unused methods**: `McpServer.removeTool`, `McpSdkToolExecutor.getTimeout`, and the extra getters in `ExpandedMcpCardOverlay` and `McpkitMcpCard` were removed (#98).
- [ ] **P2 Methods only tests call**: `SecureApiKeyCredentials.matches`, and the convenience getters on the Login, Signup and Search view models (such as `isSuccessful()`). Update the tests before removing them.
- [ ] **P2 `excute` is misspelled** (should be `execute`) in Login, Search and AddToMcpkit.
- [ ] **P2 Indentation mixes 2 and 4 spaces.**

Do not remove `Session.logout()` or `ApiKey.markUsed()`. Only tests use them today, but features in section 4 need them.

## 3. Frontend design

Problems with error display are in section 1.

### 3.1 Loading and empty states

- [ ] **P0 Home is blank while loading.** `HomeContent.showLoading()` is still a TODO.
- [ ] **P0 Home is blank when the marketplace is empty or a search finds nothing.** `HomeContent.showEmpty()` only clears the cards. The two cases need different messages.
- [ ] **P1 Add and Remove buttons do not change while a request is running**, so users may click twice.

### 3.2 Visual consistency

- [ ] **P1 The Login and Signup forms have a different background from the panel**, which leaves a grey rectangle. On Signup it only covers the top half.
- [ ] **P1 Primary buttons use two colours**: near-black on Home, dark slate on the other pages. Corner radii also vary.
- [x] **P1 Titles use different weights**: bold on Account, regular on Login, Signup and MCP kit. Done (#106).
- [x] **P1 Account uses the default system scroll bar**, unlike every other page. Done (#106).
- [x] **P1 The signed-out Account page is plain text.** Match the signed-out MCP kit page. Done (#106).
- [ ] **P2 The CSS hard-codes many colours**, and `login.css` and `signup.css` largely duplicate each other. Extract shared colours and form styles.

### 3.3 Interaction

- [ ] **P1 The sidebar does not show the current page.**
- [ ] **P1 Card details open only by hovering and holding Space.** This is hard to discover and keyboard users cannot use it. Also open details on click.
- [ ] **P2 The search box is a multi-line `TextArea`**, so the text sits too high. Use a `TextField`.
- [ ] **P2 Small text fixes**: "1 tools" should be "1 tool"; the login field is labelled "Username or email" but its placeholder only says username.
- [ ] **P2 No minimum window size.** In a narrow window the sidebar takes more than a third of the width.

## 4. Missing features that are needed

- [ ] **P0 Marketplace seed data.** The repo has no way to add servers and tools, so a new database has an empty marketplace and nothing after it works. #92 mentions a seed script, but it is kept local; commit it or add another way to load the catalog.
- [ ] **P0 Test with a real MCP client.** The user stories name Claude Desktop. Confirm that it can connect with a URL and a Bearer key, or document the client that works (the Gateway page shows a Claude Code config).
- [ ] **P0 API key list.** Revoking a key requires pasting its Key ID by hand; if the ID is lost, the key cannot be revoked. The backend also needs an endpoint that lists a user's keys.
- [ ] **P1 Log out.** `Session.logout()` exists but has no button. Logging out should also clear the login form and key details.
- [ ] **P1 Duplicate tool names.** If two servers expose a tool with the same name, only the first can be called. Consider prefixing tool names with the server.
- [ ] **P1 Run tests with `mvn test` and in CI.** The tests are hand-written `main` programs, not JUnit, so `mvn test` runs 0 tests and still reports success.
- [ ] **P2 Last-used time for keys.** The field and `ApiKey.markUsed()` exist but are never updated. Do this together with the key list.
- [x] **P2 Copy button in the new-key dialog.** Done (#106).

## 5. Already done

- [x] **Gateway page** (#96): endpoint URL, client config with a copy button, usage stats and recent calls.
- [x] **Call history** (#96): `CallRecord` is now used to record every tool call.
- [x] **README** (#94): documents `MCP_GATEWAY_URL` and the full startup steps.
- [x] **Dead code** (#98): see section 2.4.
- [x] **Naming** (#94): "MCP kit" in text and `Mcpkit` in code, instead of mixing it with "Toolkit".

## 6. Suggested order

1. Add seed data and test with a real client, so the main flow works end to end.
2. Fix the P0 and P1 items in section 1 so users see correct error messages.
3. Add the API key list and log out.
4. Run tests with `mvn test`, then do the architecture and duplicate-code work, so regressions show up immediately.
5. Finish with visual consistency.
