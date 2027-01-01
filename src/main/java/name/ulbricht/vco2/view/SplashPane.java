package name.ulbricht.vco2.view;

import javafx.scene.layout.Pane;

/// The content of the splash screen, which looks like a part of the front panel.
public final class SplashPane extends Pane {

    /// Creates the content.
    public SplashPane() {
        Fxml.loadInto(this);
        getStylesheets().add(MainView.getStylesheet());
    }
}
