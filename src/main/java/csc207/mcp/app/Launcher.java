package csc207.mcp.app;

import javafx.application.Application;

/** Entry point of the desktop application. */
public class Launcher {

  /** Enables the JavaFX preview features the window uses and starts {@link DesktopApp}. */
  public static void main(String[] args) {
    // JavaFX 25 requires opt-in for HeaderBar and StageStyle.EXTENDED.
    System.setProperty("javafx.enablePreview", "true");
    Application.launch(DesktopApp.class, args);
  }
}
