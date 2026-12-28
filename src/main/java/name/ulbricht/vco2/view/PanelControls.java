package name.ulbricht.vco2.view;

import javafx.scene.Parent;

/// Connects controls with the view model.
final class PanelControls {

    private PanelControls() {
    }

    /// Connects all controls below a node.
    ///
    /// @param parent    the node
    /// @param viewModel holds the positions
    static void connect(final Parent parent, final MainViewModel viewModel) {
        for (final var child : parent.getChildrenUnmodifiable()) {
            if (child instanceof final PanelControl control) {
                control.valueProperty().bindBidirectional(viewModel.positionProperty(control.getControl()));
            } else if (child instanceof final Parent inner) {
                connect(inner, viewModel);
            }
        }
    }
}
