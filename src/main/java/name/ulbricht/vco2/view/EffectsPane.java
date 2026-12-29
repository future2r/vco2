package name.ulbricht.vco2.view;

import javafx.scene.layout.Pane;

/// The strings, the effects and the rhythm.
public final class EffectsPane extends Pane {

    /// Creates units that are not connected.
    public EffectsPane() {
        Fxml.loadInto(this);
    }

    /// Connects the units. This is done once.
    ///
    /// @param viewModel the state of the window
    void connect(final MainViewModel viewModel) {
        PanelControls.connect(this, viewModel);
        viewModel.lessons().stepProperty().subscribe(step ->
                step.ifPresentOrElse(shown -> Hint.show(this, shown), () -> Hint.hide(this)));
    }
}
