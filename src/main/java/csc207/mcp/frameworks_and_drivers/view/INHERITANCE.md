# View class inheritance

Each branch connects a superclass to a direct subclass. Types marked JavaFX come from the framework. All other classes live under `view` and its subpackages (`content`, `navigation`, `mcpcard`, `search`).

```text
Application (JavaFX)
└── Main

Region (JavaFX)
├── HeaderBar (JavaFX)
│   └── navigation.Header (abstract)
│       └── navigation.PlatformHeader
└── Pane (JavaFX)
    ├── HBox (JavaFX)
    │   └── search.SearchBar
    ├── StackPane (JavaFX)
    │   └── content.ContentView (abstract)
    │       ├── content.AccountContent
    │       ├── content.HomeContent
    │       ├── content.LoginContent
    │       ├── content.McpGatewayContent
    │       ├── content.SignupContent
    │       └── content.ToolkitContent
    ├── VBox (JavaFX)
    │   ├── mcpcard.McpCard (abstract)
    │   │   ├── mcpcard.MarketMcpCard
    │   │   └── mcpcard.ToolkitMcpCard
    │   ├── mcpcard.McpCardsPane
    │   ├── mcpcard.McpDetailCard (abstract)
    │   │   ├── mcpcard.ExpandedMcpCardOverlay
    │   │   └── mcpcard.ToolkitDetailCard
    │   └── navigation.Sidebar (abstract)
    │       ├── navigation.FixedSidebar
    │       └── navigation.ToggleableSidebar (abstract)
    │           └── navigation.ExpandableSidebar
    └── search.OverlayLayer
```
