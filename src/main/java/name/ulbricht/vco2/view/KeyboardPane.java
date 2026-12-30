package name.ulbricht.vco2.view;

import javafx.fxml.FXML;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Pane;

import name.ulbricht.vco2.lesson.Place;

/// The keyboard with its own controls.
public final class KeyboardPane extends Pane {

    @FXML
    private KeyboardView keyboardView;
    @FXML
    private ToggleButton holdButton;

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
        viewModel.lessons().stepProperty().subscribe(step -> Hint.mark(this.holdButton, step, Place.HOLD));
        final var keys = viewModel.keys();
        this.keyboardView.setOnPress(keys::press);
        this.keyboardView.setOnRelease(keys::release);
        final var hold = this.holdButton.selectedProperty();
        hold.bindBidirectional(keys.holdingProperty(viewModel.getDevice()));
        viewModel.deviceProperty().subscribe((before, after) -> {
            hold.unbindBidirectional(keys.holdingProperty(before.intValue()));
            hold.bindBidirectional(keys.holdingProperty(after.intValue()));
        });
        final Runnable showChord = () ->
                this.keyboardView.showChord(viewModel.getPiece().device(viewModel.getDevice()).held());
        viewModel.pieceProperty().subscribe(showChord);
        viewModel.deviceProperty().subscribe(showChord);
    }

    /// Returns the keys.
    KeyboardView keys() {
        return this.keyboardView;
    }
}
