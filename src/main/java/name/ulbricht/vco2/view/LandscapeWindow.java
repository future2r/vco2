package name.ulbricht.vco2.view;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;

import name.ulbricht.vco2.Messages;

/// The window with the landscape of the sound, in front of the main window. The keys work as if the main window had the
/// focus, so that one can play here as well.
final class LandscapeWindow {

    private static final double WIDTH = 1000;
    private static final double HEIGHT = 600;
    private static final double MIN_WIDTH = 400;
    private static final double MIN_HEIGHT = 280;

    private final Stage stage = new Stage();

    /// Creates the window, which is still closed.
    ///
    /// @param viewModel   the state of the main window
    /// @param root        the content of the main window
    /// @param releaseKeys releases everything that is held by the keyboard
    LandscapeWindow(final MainViewModel viewModel, final Node root, final Runnable releaseKeys) {
        final var pane = new LandscapePane(viewModel.scope());
        final var scene = new Scene(pane, WIDTH, HEIGHT);
        scene.getStylesheets().add(MainView.getStylesheet());
        scene.addEventHandler(KeyEvent.ANY, event -> {
            if (event.getCode() != KeyCode.ESCAPE) {
                Event.fireEvent(root, event);
            } else if (event.getEventType() == KeyEvent.KEY_PRESSED) {
                this.stage.close();
            }
            event.consume();
        });
        WindowFocus.onLost(pane, releaseKeys);
        this.stage.setScene(scene);
        this.stage.setMinWidth(MIN_WIDTH);
        this.stage.setMinHeight(MIN_HEIGHT);
        this.stage.titleProperty().bind(viewModel.sounds().nameProperty()
                .map(name -> Messages.format("application.windowTitle", Messages.format("landscape.title"), name)));
        this.stage.initOwner(root.getScene().getWindow());
        if (root.getScene().getWindow() instanceof final Stage owner) {
            this.stage.getIcons().setAll(owner.getIcons());
        }
    }

    /// {@return whether the window is open}
    ReadOnlyBooleanProperty showingProperty() {
        return this.stage.showingProperty();
    }

    /// Opens or closes the window.
    ///
    /// @param open whether to open it
    void show(final boolean open) {
        if (open) {
            this.stage.show();
        } else {
            this.stage.close();
        }
    }
}
