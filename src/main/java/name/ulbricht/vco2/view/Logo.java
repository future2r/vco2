package name.ulbricht.vco2.view;

import javafx.scene.layout.StackPane;

/// The logo of the application: the letters V and C, and a circle with a sawtooth wave and a small 2. Its shapes
/// are in the FXML file, its colors in the style sheet.
public final class Logo extends StackPane {

    /// Creates the logo.
    public Logo() {
        Fxml.loadInto(this);
    }
}
