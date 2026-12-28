package name.ulbricht.vco2.view;

import java.io.IOException;

import javafx.fxml.FXMLLoader;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;

/// Loads the content of the main window.
public final class MainView {

    private MainView() {
    }

    /// Loads the main view from its FXML file.
    ///
    /// @param engine plays the sound
    /// @return the loader, which holds the root node and the [MainViewController]
    /// @throws IOException if the FXML file cannot be loaded
    public static FXMLLoader load(final Engine engine) throws IOException {
        final var loader = new FXMLLoader(MainView.class.getResource("MainView.fxml"), Messages.getBundle());
        loader.setControllerFactory(_ -> new MainViewController(engine));
        loader.load();
        return loader;
    }

    /// Returns the style sheet of the application.
    static String getStylesheet() {
        return MainView.class.getResource("MainView.css").toExternalForm();
    }
}
