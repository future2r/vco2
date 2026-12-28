package name.ulbricht.vco2.view;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.stage.Window;

/// Tells when a window loses the focus. The release of a key or a button may then go to another window.
final class WindowFocus {

    private WindowFocus() {
    }

    /// Runs an action whenever the window of a node loses the focus.
    ///
    /// @param node   the node
    /// @param action the action
    static void onLost(final Node node, final Runnable action) {
        node.sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::focusedProperty).orElse(false)
                .subscribe(focused -> {
                    if (!focused) {
                        action.run();
                    }
                });
    }
}
