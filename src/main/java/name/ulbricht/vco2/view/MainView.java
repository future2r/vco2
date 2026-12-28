package name.ulbricht.vco2.view;

import java.io.IOException;

import javafx.fxml.FXMLLoader;

import name.ulbricht.vco2.Messages;

/// Loads the content of the main window.
public final class MainView {

    private MainView() {
    }

    /// Loads the main view from its FXML file.
    ///
    /// @param viewModel the state of the window
    /// @return the loader, which holds the root node and the [MainViewController]
    /// @throws IOException if the FXML file cannot be loaded
    public static FXMLLoader load(final MainViewModel viewModel) throws IOException {
        final var loader = new FXMLLoader(MainView.class.getResource("MainView.fxml"), Messages.getBundle());
        loader.setControllerFactory(_ -> new MainViewController(viewModel));
        loader.load();
        return loader;
    }

    /// Returns the style sheet of the application.
    static String getStylesheet() {
        return MainView.class.getResource("MainView.css").toExternalForm();
    }
}
