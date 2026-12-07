# Team Contract

**Course:** CSC207H1F — Software Design (TUT0201, Group 23)  
**Project:** MCP Integration Platform

This contract sets out observable, measurable, and specific expectations for how our team collaborates, tracks progress, reviews code, and resolves disagreements throughout the course project.

## Roles and Responsibilities

Each team member leads distinct end-to-end features while sharing responsibility for testing, Clean Architecture compliance, documentation, and final presentation preparation:

- **Bingyi Li (`NOnameavalable`)**: JavaFX desktop application shell and visual design, Home marketplace and MCP card/detail views, `LoadMcps`, `ListMcpkit`, and `AddToMcpkit` use cases, `McpkitContent` view, shared toast notification and error-messaging system, Passive View + `PageBinder` architecture design, and UI/architecture PR reviews.
- **Zhiyi Zhang (`Zhiyi1214`)**: Core domain entities, SQLite and HTTP DAO layer, `McpGatewayServer` and `GatewayLauncher`, `Invoke` use case and `McpSdkToolExecutor`, `RemoveFromMcpkit` / `ListCallHistory` backend, `McpGatewayContent`, `UsageContent` / `UsageChart`, and the dashboard components (`PageHeader`, `StatTile`, `ScrollingPage`, `DashboardStyles`) that replaced `DashboardLayout`, JUnit 5 + Surefire migration, Checkstyle CI setup, and cloud/Docker deployment and PR reviews.
- **Mingyang Xu (`Savannah278`)**: `Signup`, `CreateApiKey`, and `RevokeApiKey` use cases and views (`SignupContent`, `AccountButton`, `ApiKeyCard`), User and ApiKey entities and their unit tests, desktop request executor refactoring, project documentation (`README.md`), and protocol/Clean Architecture PR reviews.
- **Jiaheng Wu (`AaaaRs`)**: `Login` and `SearchMarket` use cases, `LoginContent` view, `PageBinder` refactoring (`HomePageBinder`, `LoginPageBinder`, `SignupPageBinder`), Account/Gateway UI integration, and PR reviews.

**Shared responsibilities:**
- Implement JUnit 5 unit and integration tests for owned interactors and components, targeting full Entity and Use Case line coverage.
- Keep `main` compiling (`mvn test-compile`), passing tests (`mvn test`), and passing Checkstyle.
- Review teammates' pull requests constructively and prepare individual demo and Q&A segments for the final presentation.

## Communication and Progress

### Team Norms

- **Primary Channels:**
  - **WeChat group** for daily coordination, meeting scheduling, PR review pings, and blocker announcements.
  - **GitHub Issues and Pull Request comments** for documenting bugs, architectural decisions, interface contracts, and follow-up work.
- **Response Time:**
  - Members respond to direct mentions (`@`) and PR review requests within **24 hours** on regular days, and within **12 hours** during the 48 hours leading up to a milestone or deadline.
- **Meetings and Attendance:**
  - **Weekly tutorials (TUT0201, BA3175):** All members attend on time (within 10 minutes of the start of lab) to sync with the TA and review milestone status.
  - **Working sessions:** Hold in-person sessions (e.g., at Robarts Library) as needed for architecture design and integration, with Zoom/voice dial-in supported when a member cannot attend in person.
  - **Planned absences:** If a member cannot attend a lab or meeting due to exams, illness, or personal reasons, they notify the group in advance and catch up asynchronously from the meeting notes.
- **Progress Tracking and Blockers:**
  - Track work against the four course milestones and keep an up-to-date list of open work in GitHub Issues.
  - Flag interface dependencies or schedule conflicts at least **24 hours** before a deadline so teammates can agree on stubs/interfaces or adjust handoffs without blocking integration.

### Summary of Key Team Check-ins and Milestones

| Date | Format / Location | Key Decisions and Progress |
|---|---|---|
| **2026-11-14** | In-person (Robarts Library 2265) | Drafted initial user stories, architecture diagram, and initial module ownership across Entities, Use Cases, DAO/Gateway, and Views. |
| **2026-11-16** | Tutorial (BA3175) | Converged on the 9 core MVP user stories, aligned on MCP protocol specs, and confirmed scope with the TA. |
| **2026-11-17 – 11-18** | In-person (RB) & WeChat | Standardized JDK 23+, added a dedicated `Controller` per use case, and unified all ViewModels on JavaFX `Property` bindings. |
| **2026-11-20** | Hybrid (RB 4F + Zoom) | Mid-sprint integration check-in across desktop UI, authentication, and backend DAO progress. |
| **2026-11-21 – 11-22** | WeChat & GitHub PRs | Enabled GitHub Actions Checkstyle; aligned on not exposing `passwordHash` or raw entities in `LoginOutputData`; added unique email enforcement and reduced `Signup` to a single HTTP save request. |
| **2026-11-23 – 11-24** | Tutorial (BA3175) & WeChat | Added `LoadMcps` use case, moved HTTP DAO creation into `app` factories, and evaluated cloud-side vs. desktop-side interactor placement. |
| **2026-11-28** | WeChat & CAVE CLI audit | Identified entity leakage across use-case boundaries via CAVE CLI; adopted immutable `McpData` DTOs instead of `JSONObject` or entity objects. |
| **2026-11-30 – 12-01** | Tutorial (BA3175) & WeChat | Reviewed final rubric; optimized `AddToMcpkit` to single-item `O(1)` insert; adopted the Passive View + `PageBinder` architecture to decouple views from controllers/view models. |
| **2026-12-04** | In-person (RB) & GitHub PRs | Shipped `McpSdkToolExecutor` and cloud `GatewayLauncher`; enforced JSON-RPC 2.0 validation and Passive View isolation in PR reviews; unified `Mcpkit` naming and compiled `docs/needs-change.md`. |
| **2026-12-05** | In-person (RC 5F) & WeChat | Migrated tests to JUnit 5 + Surefire, added Usage analytics & dashboard components (`UsageContent`, `DashboardLayout`), unified frontend styling and shared toast notices, resolved `HomePageBinder` search error handling, and finalized virtual-thread vs. sequential desktop request executors. |

## Git and Code Review

- **Branching Strategy:**
  - Create descriptive branches (`feature/...`, `fix/...`, `refactor/...`, `ui/...`, `docs/...`) from an up-to-date `main`.
  - Keep work-in-progress code with unfinished `TODO`s on feature branches; never push broken or unreviewed code directly to `main`.
- **Pre-PR Verification:**
  - Authors self-review their diff, verify `mvn test-compile` and `mvn test` pass locally, and confirm GitHub Actions Checkstyle passes before requesting review.
  - PR titles and descriptions clearly state the purpose, interface/dependency impacts, and test coverage.
- **Peer Review Standards:**
  - Every PR requires review and approval from at least **one** teammate before merging (**two** reviewers for large cross-layer PRs).
  - Reviewers check correctness, edge cases, algorithmic efficiency, code quality, and Clean Architecture boundaries (no entity leakage across boundaries, Passive View + `PageBinder` separation, protocol parsing kept in outer adapters).
  - Actionable feedback is posted as GitHub PR comments; agreed non-blocking follow-ups are tracked as GitHub Issues.
  - If a merged PR breaks `main` or introduces a regression, the team reverts it promptly and fixes it on a branch.

## Conflict Resolution and Handoffs

- **Technical Disagreements:**
  - Discuss design trade-offs openly with concrete pros/cons in WeChat or a short sync call, prioritizing Clean Architecture compliance, simplicity, and alignment with the CSC207 project rubric.
  - Aim for consensus; if consensus cannot be reached, decide by majority vote and document the decision in GitHub Issues or `docs/`.
- **Workload Balancing and Handoffs:**
  - When a member is overloaded by exams or blocked on an unfamiliar layer, they notify the team early so members can pair, provide interface stubs, or coordinate a clean handoff.
  - Whenever a member edits another teammate's files during cross-layer integration or refactoring, they notify the owner in WeChat and explain the changes in the PR.
- **Accountability and Escalation:**
  - All members commit to fair, honest peer evaluations based on the observable criteria in this contract.
  - If a disagreement or participation concern cannot be resolved respectfully within the team after direct discussion, the team will contact the TUT0201 TA or course instructor by email for mediation.

## Signatures

By adding their name below (and approving the pull request merging this contract into `main`), each team member acknowledges and agrees to the terms above.

| Member | GitHub | UofT Email | Signature | Date |
|---|---|---|---|---|
| Bingyi Li | `NOnameavalable` | `ricbli.li@mail.utoronto.ca` | Bingyi Li | 2026-12-05 |
| Zhiyi Zhang | `Zhiyi1214` | `zhiyi.zhang@mail.utoronto.ca` | Zhiyi Zhang | 2026-12-05 |
| Mingyang Xu | `Savannah278` | `savannah.xu@mail.utoronto.ca` | Mingyang Xu | 2026-12-05 |
| Jiaheng Wu | `AaaaRs` | `jiahenggg.wu@mail.utoronto.ca` | Jiaheng Wu | 2026-12-05 |
