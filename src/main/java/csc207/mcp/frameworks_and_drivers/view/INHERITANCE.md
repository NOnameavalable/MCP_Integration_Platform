# View class inheritance

Each branch connects a superclass to a direct subclass. Types marked JavaFX come from the framework. All other classes live under `view` and its subpackages (`component`, `content`, `navigation`, `mcpcard`, `search`).

```text
Application (JavaFX)
└── Main

Region (JavaFX)
├── Control (JavaFX)
│   └── Labeled (JavaFX)
│       └── ButtonBase (JavaFX)
│           └── Button (JavaFX)
│               └── component.CopyButton
├── HeaderBar (JavaFX)
│   └── navigation.Header (abstract)
│       └── navigation.PlatformHeader
└── Pane (JavaFX)
    ├── HBox (JavaFX)
    │   ├── component.PageHeader
    │   └── search.SearchBar
    ├── StackPane (JavaFX)
    │   ├── navigation.AccountButton
    │   └── content.ContentView (abstract)
    │       ├── content.HomeContent
    │       ├── content.AuthFormContent (abstract)
    │       │   ├── content.LoginContent
    │       │   └── content.SignupContent
    │       ├── content.McpGatewayContent
    │       ├── content.UsageContent
    │       └── content.McpkitContent
    ├── VBox (JavaFX)
    │   ├── component.ScrollingPage
    │   ├── component.StatTile
    │   ├── content.ApiKeyCard
    │   ├── mcpcard.McpCard (abstract)
    │   │   ├── mcpcard.MarketMcpCard
    │   │   └── mcpcard.McpkitMcpCard
    │   ├── mcpcard.McpCardsPane
    │   ├── mcpcard.McpDetailCard (abstract)
    │   │   ├── mcpcard.ExpandedMcpCardOverlay
    │   │   └── mcpcard.McpkitDetailCard
    │   └── navigation.Sidebar (abstract)
    │       ├── navigation.FixedSidebar
    │       └── navigation.ToggleableSidebar (abstract)
    │           └── navigation.ExpandableSidebar
    └── search.OverlayLayer
```
