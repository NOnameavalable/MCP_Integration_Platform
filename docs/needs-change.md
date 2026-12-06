# Needs Change

Last reviewed: 2026-12-05, against `main` at `7e2ec03`.

- **P0**: blocks the main flow or the demo
- **P1**: should be done
- **P2**: nice to have

Each issue appears in one place only. Everything about error messages is in section 1 and is not repeated elsewhere.

## 1. Error messages

### 1.1 Errors are never shown to the user

- [x] **P0 Home shows a blank page when loading fails.** Home shows a dedicated load error (#114). A search error leaves the current content visible (#116).
- [x] **P0 Home cannot retry after a failed load.** The Retry button reloads the catalog through `HomePageBinder` (#114).
- [x] **P0 The MCP kit page says "Your MCP kit is empty" when loading fails.** Load errors have a dedicated state with a Retry button (#114).
- [x] **P0 Adding to the MCP kit fails silently.** `AddToMcpkitPresenter` publishes feedback for failed adds (#104).
- [x] **P0 Removing from the MCP kit fails silently.** `RemoveFromMcpkitPresenter` publishes feedback even when the kit still has servers (#104).

### 1.2 Errors are wrong or get lost

- [x] **P1 A successful add can be reported as a failure.** The add response already includes the updated MCP kit, so the binder needs no separate refresh after adding.
- [x] **P1 The add-failure message is overwritten immediately.** Add failures publish a notice separately from the kit list state (#104).
- [x] **P1 "Already in your MCP kit" is lost.** A duplicate association maps to `ALREADY_IN_KIT` and displays its own message (#104).

### 1.3 Wording

- [x] **P1 Login errors.** "You are not a User, please try again" and "Wrong Password" reveal whether an account exists. Use one message: "Incorrect username/email or password." Done (#104).
- [x] **P1 The remove message is debug text.** The presenter now shows messages such as "Removed from your MCP kit" and "This server was not in your MCP kit." (#104).
- [ ] **P2 MCP kit list messages.** "Invalid user ID", "Failed to load mcpkit" and "List mcpkit successful" are not written for users and do not match the tone used elsewhere.
- [ ] **P2 Broken text from the rename.** `McpkitContent` reports a missing stylesheet as `"Missing /styles/MCP kit.css"`; the real path is `/styles/mcpkit.css`. Only the message is wrong.
- [ ] **P2 One message style.** Say what happened and what to do next, for example "Unable to load your MCP kit. Please try again."

### 1.4 Inconsistent placement and handling

- [x] **P1 Where errors appear.** Login shows them at the bottom of the form, Signup above the button, and Account at the very bottom of the page, which may need scrolling. Fixed by the notice component in 1.5. Done with toasts (#104).
- [ ] **P1 Two failure styles in presenters.** Remove now calls `prepareFailView`. List still calls `prepareView(...)` with a success flag.
- [ ] **P2 Two failure styles in binders.** Account uses `runAsync(work, failureHandler)`; Home and MCP kit write their own `try/catch` inside `runAsync`. Use `runAsync(work, failureHandler)`.
- **P2 The same message is written twice.**
  - [x] Add to MCP kit passes a failure kind to the presenter, which owns the message (#104).
  - [ ] "Unable to load marketplace servers…" in `LoadMcpsInteractor` and `LoadMcpsPresenter`
  - [ ] "Downstream MCP server unavailable / timed out" in `McpSdkToolExecutor` and `InvokePresenter`
- [ ] **P2 Error types are compared as strings.** A downstream timeout becomes `"504"`, and `InvokeInteractor` compares strings to detect it. Use an enum or a dedicated exception. `InvokeResponse` should store the status code as an `int`.

### 1.5 Shared notice component (decided)

One reusable component shows every message in the app. Styles are defined once, and every page calls the same entry point, for example `notify(ERROR, "...")`. It lives in `frameworks_and_drivers/view`; presenters and view models only provide the message and its type, and the binder decides where it appears.

| Type | Colour and icon | Where | When it goes away | Examples |
|---|---|---|---|---|
| **Success** | Green, ✓ | Toast, bottom right | Disappears after a few seconds | Account created, added to MCP kit, removed, key created |
| **Error** | Red, ! | **Action or network error**: toast<br>**Input error**: banner inside the form | Stays until the user clicks ✕ or Retry | Toast: add failed, remove failed, catalog failed to load (with Retry)<br>Banner: passwords do not match, incorrect username/email or password |
| **Info** | Grey, i | Toast; a banner when it must stay visible | Toasts disappear after a few seconds; banners stay | Key revoked, "Save your API key now. You cannot view it again." |

The only placement rule: **messages about a specific input go in the form; everything else is a toast.**

- [x] **P1 Build the shared toast stack.** It has success, error and info types, a close button, and stacks bottom-right with the newest toast at the bottom (#104). Error toasts now also close automatically (#114).
- [ ] **P1 Inline banner and optional toast actions.** The shared notice component currently supports toasts. Retry is available in the page error state.
- [x] **P1 Replace the sign-up success dialog.** Successful signup opens Login and shows a personalized "Account created" toast. The old dialog was removed (#114).
- [ ] **P1 Prefill the username after signup.** The login page opens without prefilling the new username.
- [x] **P1 Move action feedback onto the shared toast stack.** Login and Signup feedback, MCP kit add/remove, and API key creation/revocation use shared notices (#104, #114).
- [ ] **P1 Remaining notice placements from the design above.** Form errors currently use toasts. Catalog load failures use a page error state with Retry.
- [ ] **P2 Login page title for new users.** "Welcome back." reads oddly right after signing up; change it or hide it when arriving from sign-up.
- [ ] **P2 Confirm the green.** The red matches the existing Remove button; the success green (`#17B26A` icon, `#ECFDF3` background) is a new colour for the team to approve.

The table describes the original notice design. The checklist records what is implemented and where it differs.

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

Keep `Session.logout()` for the Account logout button and `ApiKey.markUsed()` for the planned last-used timestamp.

## 3. Frontend design

Problems with error display are in section 1.

### 3.1 Loading and empty states

- [x] **P0 Home is blank while loading.** Home shows a loading state while it fetches the catalog (#114).
- [x] **P0 Home is blank when the marketplace is empty or a search finds nothing.** Home displays distinct "No MCP servers yet" and "No matching servers" states (#114).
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
- [x] **P2 Login field placeholder.** It now says "Enter your username or email".
- [ ] **P2 Singular tool count on marketplace cards.** The compact card still displays "1 tools" when it shows a count of one.
- [ ] **P2 No minimum window size.** In a narrow window the sidebar takes more than a third of the width.

## 4. Missing features that are needed

- [ ] **P0 Marketplace seed data.** The repo has no way to add servers and tools, so a new database has an empty marketplace and nothing after it works. #92 mentions a seed script, but it is kept local; commit it or add another way to load the catalog.
- [ ] **P0 Test with a real MCP client.** The user stories name Claude Desktop. Confirm that it can connect with a URL and a Bearer key, or document the client that works (the Gateway page shows a Claude Code config).
- [ ] **P0 API key list.** Revoking a key requires pasting its Key ID by hand; if the ID is lost, the key cannot be revoked. The backend also needs an endpoint that lists a user's keys.
- [x] **P1 Log out.** Account has a logout button. The key card clears its details on an authentication state change (#106).
- [ ] **P1 Clear the login identifier on logout.** The login binder clears the password, but logout does not reset the username or email input.
- [ ] **P1 Duplicate tool names.** If two servers expose a tool with the same name, only the first can be called. Consider prefixing tool names with the server.
- [x] **P1 Run tests with `mvn test`.** JUnit 5 and Maven Surefire now run the test suite (#100).
- [ ] **P1 Run tests in CI.** The current GitHub Actions workflow runs Checkstyle only.
- [ ] **P2 Last-used time for keys.** The field and `ApiKey.markUsed()` exist but are never updated. Do this together with the key list.
- [x] **P2 Copy button in the new-key dialog.** Done (#106).

## 5. CSC207 requirements and final deliverables

### 5.1 Course requirements

- [x] **Confirm course approval for JavaFX.** The course team approved JavaFX. [Project expectations](https://q.utoronto.ca/courses/444184/pages/project-expectations)
- [ ] **P1 Publish the signed team contract.** A local `TeamContract.md` exists but is untracked and contains only section headings. Fill in the guiding questions, have every member sign by adding their name at the bottom, and merge it through a PR approved by the entire team. [Team contract instructions](https://q.utoronto.ca/courses/444184/pages/team-contract)
- [ ] **P0 Identify each member's complete MVP use case.** The README names one member and leaves seven of ten use case leads unconfirmed. List all members, assign each a distinct and substantial story, and link the PRs showing their contribution to the use case, adapters and UI. Per the course, "take the lead" means writing most of the interactor and its interfaces, the use case's own controller and presenter, the UI that triggers it, and the UI update afterwards. [User story requirements](https://q.utoronto.ca/courses/444184/pages/developing-project-user-stories) · [README and MVP instructions](https://q.utoronto.ca/courses/444184/pages/project-readme-and-minimum-viable-product-mvp)
- [x] **Use pull requests throughout development.** The Git history shows repeated feature, test and refactoring PRs. [Project pull requests](https://github.com/NOnameavalable/MCP_Integration_Platform/pulls?q=is%3Apr+is%3Amerged)
- [ ] **P1 Verify individual contribution evidence.** For each member, record at least one substantial PR for their assigned work, one review of a teammate's PR, and a runnable scenario they can demonstrate. The repository confirms examples of all three activities across the team, but the full member-by-member record has not been verified. [Project timeline](https://q.utoronto.ca/courses/444184/pages/project-timeline-2) · [Individual scale factor](https://q.utoronto.ca/courses/444184/pages/project-individual-scale-factor)
- [x] **Provide at least one unit test per interactor.** All 11 interactors have corresponding tests. Existing local Surefire reports showed 163 tests with zero failures, errors or skips before the final reviewed merge.
- [ ] **P0 Verify 100% line coverage in the Entity and Use Case layers.** This was the December 4 milestone. Generate coverage on the submitted commit and close any uncovered lines. The existing test reports show counts and outcomes without line coverage. [Project timeline](https://q.utoronto.ca/courses/444184/pages/project-timeline-2)
- [x] **Implement persistence.** SQLite saves and loads accounts, API keys and MCP kit associations. HTTP DAO integration tests exercise the persistence path.
- [ ] **P0 Verify use of an external API in the demo.** The SDK adapter and local integration tests exercise a test downstream MCP server. Record a successful call to a real external provider, including the provider's docs, the tool, sample input and returned result. Use the catalog seed and client check in section 4 to make this reproducible. [Project expectations](https://q.utoronto.ca/courses/444184/pages/project-expectations)
- [ ] **P1 Bring the README and diagrams up to date.** Keep the existing project overview, stories, use cases, API links and run instructions. Add current screenshots and the external API result (the course asks the README to state whether each listed API has been called successfully), remove the deleted `Mcpkit` entity and `User.getMcpkit()` from the model docs, and place API key interactions on the Gateway page. [README and MVP instructions](https://q.utoronto.ca/courses/444184/pages/project-readme-and-minimum-viable-product-mvp)

### 5.2 Presentation rubric and evidence to prepare

| Rubric item | Points | Project evidence |
|---|---:|---|
| Presentation materials | 15 | Prepare final slides with readable screenshots and diagrams. Final slides have not been verified. |
| Presentation delivery | 15 | All members are required to present. Assign each member a speaking part and rehearse within about 15 minutes, plus up to 5 minutes of questions. |
| Demo | 10 | Show each member's story in a prepared flow. Browse or search, add to kit, invoke a real tool, show Usage, and demonstrate that removal or revocation prevents another call. |
| Question answering | 5 | Allow up to five minutes. Each member should be ready to explain their use case, design decisions and failure paths. |
| Specification | 10 | Describe what the user can do, then connect the MVP stories to their use cases. |
| Project scope | 5 | Show at least one distinct, substantial story per member and identify its lead. |
| API usage | 5 | Explain what the external MCP API does in the project and show a successful call and result. |
| Data persistence | 5 | Show a write and a later read. For example, add a server, restart or sign in again, and reload the saved kit. |
| Clean Architecture | 10 | Show an overview dependency diagram and one use case walkthrough. Explain the use case boundaries and discuss the current dependency between view startup and app wiring. See section 2.1. |
| Overall design | 10 | For Excellent, explain two concrete SOLID principles, one pattern introduced by the team, and one example of extensibility. The MCP SDK Adapter and replaceable executor interface are available examples. Exceptional also asks for appropriate use of a pattern outside those taught in class. |
| Code quality | 10 | Show Checkstyle evidence and a representative reviewed PR. Checkstyle passed on `7e2ec03`. Include the final test and coverage results once verified. |

[Draft project rubric (Nov 15)](https://q.utoronto.ca/courses/444184/files/46148571) (Canvas still labels this a draft; check for a final version before presenting. Point values above have not been re-checked against the PDF.) · [Presentation expectations and template](https://q.utoronto.ca/courses/444184/pages/final-project-presentation-expectations) · [Checkstyle run](https://github.com/NOnameavalable/MCP_Integration_Platform/actions/runs/47575576069)

### 5.3 Schedule and submissions

- [ ] **P0 Present on Monday, December 7, 1:30–1:45 p.m. in BA3175.** This is the slot for TUT0201 Group 23. Check the room display connection ahead of time and have a working copy ready for questions. [Presentation schedule](https://q.utoronto.ca/courses/444184/pages/final-project-presentation-schedule)
- [ ] **P0 Verify the team submission in MarkUs.** Upload the slides by the end of Tuesday, December 8, preferably before presenting. Submit the team's GitHub URL if it was not submitted earlier. Confirm the group name on MarkUs' "GroupProject" assignment matches TUT0201-Group23 on the schedule. The upload status has not been verified. [End-of-term deliverables](https://q.utoronto.ca/courses/444184/pages/end-of-term-deliverables)
- [ ] **P1 Complete the individual Clean Architecture Reflection Quiz.** Due December 8 at 11:59 p.m. Toronto time. [Reflection quiz](https://q.utoronto.ca/courses/444184/quizzes/519344)
- [ ] **P1 Confirm course notes exercises are submitted in MarkUs.** Each member, by the end of December 8. [End-of-term deliverables](https://q.utoronto.ca/courses/444184/pages/end-of-term-deliverables)
- **Optional individual submissions.** Reflection and peer evaluations are due in MarkUs by the end of December 8 if submitting. The course strongly recommends them if there are concerns about individual contribution or the grade multiplier. [End-of-term deliverables](https://q.utoronto.ca/courses/444184/pages/end-of-term-deliverables) · [Individual scale factor](https://q.utoronto.ca/courses/444184/pages/project-individual-scale-factor)

## 6. Suggested order

1. Confirm each member's use case lead.
2. Complete, sign and merge `TeamContract.md`.
3. Seed the catalog, prove one real external call, and record the full demo flow.
4. Rerun tests and verify line coverage for Entity and Use Case.
5. Update the README and slides with proof, and rehearse within about 15 minutes with every member speaking.
6. Upload slides to MarkUs, check the GroupProject group name, and confirm each member's quiz and course notes exercises.
