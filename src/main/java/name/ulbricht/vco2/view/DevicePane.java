package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Piece;

/// One device in the bar above the panel: its name, whether it is on, what plays it, its level and its pan.
public final class DevicePane extends VBox {

    private static final PseudoClass CHOSEN = PseudoClass.getPseudoClass("chosen");
    private static final PseudoClass OFF = PseudoClass.getPseudoClass("off");

    @FXML
    private Label numberLabel;
    @FXML
    private Button nameButton;
    @FXML
    private PanelToggle powerButton;
    @FXML
    private PanelToggle playButton;

    private int device;
    private MainViewModel viewModel;

    /// Creates a device that is not connected.
    public DevicePane() {
        Fxml.loadInto(this);
    }

    /// {@return the number of the device from 0}
    public int getDevice() {
        return this.device;
    }

    /// Sets which device it is.
    ///
    /// @param newDevice the number from 0
    public void setDevice(final int newDevice) {
        this.device = newDevice;
        this.numberLabel.setText(String.valueOf(newDevice + 1));
    }

    /// Connects the device. This is done once.
    ///
    /// @param newViewModel the state of the window
    void connect(final MainViewModel newViewModel) {
        this.viewModel = newViewModel;
        PanelControls.connect(this, newViewModel, this.device);
        this.powerButton.valueProperty().subscribe(on -> pseudoClassStateChanged(OFF, on.doubleValue() < 0.5));
        newViewModel.deviceProperty().subscribe(chosen ->
                pseudoClassStateChanged(CHOSEN, chosen.intValue() == this.device));
        newViewModel.pieceProperty().subscribe(this::show);
        newViewModel.lessons().stepProperty().subscribe(this::mark);
        this.nameButton.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                newViewModel.askForName();
            }
        });
        // beside its controls
        addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getTarget() == this || getChildren().contains(event.getTarget())) {
                handleChoose();
            }
        });
    }

    /// Marks what a step of the introduction is about, whichever device is chosen.
    private void mark(final Optional<LessonStep> step) {
        final var marks = step.map(shown -> shown.marks(this.device)).orElse(Marks.NONE);
        getChildren().forEach(row -> Hint.show((Parent) row, marks));
        Hint.mark(this.nameButton, step.filter(shown -> shown.device() == this.device), Place.DEVICE);
    }

    private void show(final Piece piece) {
        final var shown = piece.device(this.device);
        this.nameButton.setText(shown.name());
        this.nameButton.setAccessibleText(Messages.format("status.device", this.device + 1, shown.name()));
        final String player;
        if (shown.patch().get(Control.DEVICE_SEQUENCED) > 0.5) {
            player = "sequencer";
        } else {
            player = shown.held().isEmpty() ? "keys" : "chord";
        }
        this.playButton.setText(Messages.format("device." + player));
    }

    @FXML
    private void handleChoose() {
        this.viewModel.chooseDevice(this.device);
    }
}
