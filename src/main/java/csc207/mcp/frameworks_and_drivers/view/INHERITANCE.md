# View class inheritance

Each branch connects a superclass to a direct subclass. Types marked JavaFX come from the framework. All other classes live under `view` and its subpackages (`component`, `content`, `navigation`, `mcpcard`, `search`).

```text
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

`MainWindow`, in `view` itself, does not extend any JavaFX class: it builds the window from the classes above (header, sidebars, pages, overlay, toasts) and shows it on a `Stage`. The JavaFX `Application` subclass is `app.DesktopApp`. It is outside `view` because it wires the use cases, and no class in `view` may depend on `app`.
