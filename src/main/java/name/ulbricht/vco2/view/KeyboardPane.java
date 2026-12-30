package name.ulbricht.vco2.view;

import javafx.fxml.FXML;
import javafx.scene.layout.Pane;

/// The keyboard with its own controls.
public final class KeyboardPane extends Pane {

    @FXML
    private KeyboardView keyboardView;

    /// Creates a keyboard that is not connected.
    public KeyboardPane() {
        Fxml.loadInto(this);
    }

    /// Connects the keyboard. This is done once.
    ///
    /// @param viewModel the state of the window
    void connect(final MainViewModel viewModel) {
        PanelControls.connect(this, viewModel);
        viewModel.marksProperty().subscribe(marks -> Hint.show(this, marks));
        this.keyboardView.setOnPress(viewModel::press);
        this.keyboardView.setOnRelease(viewModel::release);
    }

    /// Returns the keys.
    KeyboardView keys() {
        return this.keyboardView;
    }
}
