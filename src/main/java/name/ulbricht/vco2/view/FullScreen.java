package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.Window;

import name.ulbricht.vco2.Messages;

/// Connects a menu item with the full screen of its window. The window decides about the state, because the system can
/// end the full screen, too.
final class FullScreen {

    private final Node root;
    private final CheckMenuItem item;

    /// Whether the key of the menu item is held. It would switch again with every repetition.
    private boolean keyDown;

    private FullScreen(final Node root, final CheckMenuItem item) {
        this.root = root;
        this.item = item;
    }

    /// Lets a menu item, its key and the Escape key switch the full screen.
    ///
    /// @param root the root of the scene
    /// @param item the menu item with its accelerator
    static void connect(final Node root, final CheckMenuItem item) {
        final var fullScreen = new FullScreen(root, item);
        root.sceneProperty().flatMap(Scene::windowProperty).subscribe(fullScreen::connectWindow);
        root.addEventFilter(KeyEvent.ANY, fullScreen::ignoreRepetition);
        // a handler, not a filter: first Escape closes or cancels what is open in the window
        root.addEventHandler(KeyEvent.KEY_PRESSED, fullScreen::leave);
        WindowFocus.onLost(root, () -> fullScreen.keyDown = false);
    }

    private void connectWindow(final Window window) {
        if (window instanceof final Stage stage) {
            // otherwise, the window would take the Escape key before everything else
            stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
            stage.setFullScreenExitHint(Messages.format("fullScreen.hint"));
            stage.fullScreenProperty().subscribe(this.item::setSelected);
            this.item.setOnAction(_ -> stage.setFullScreen(this.item.isSelected()));
        }
    }

    private void ignoreRepetition(final KeyEvent event) {
        if (event.getEventType() == KeyEvent.KEY_RELEASED) {
            this.keyDown = this.keyDown && !isKey(event);
        } else if (event.getEventType() == KeyEvent.KEY_PRESSED && isKey(event)) {
            if (this.keyDown) {
                event.consume();
            }
            this.keyDown = true;
        }
    }

    private static boolean isKey(final KeyEvent event) {
        return event.getCode() == KeyCode.F11;
    }

    private void leave(final KeyEvent event) {
        stage().filter(stage -> event.getCode() == KeyCode.ESCAPE && stage.isFullScreen()).ifPresent(stage -> {
            stage.setFullScreen(false);
            event.consume();
        });
    }

    private Optional<Stage> stage() {
        return Optional.ofNullable(this.root.getScene()).map(Scene::getWindow).filter(Stage.class::isInstance)
                .map(Stage.class::cast);
    }
}
