package name.ulbricht.vco2.view;

import java.util.List;
import java.util.Optional;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.css.PseudoClass;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Piece;

/// One device in the bar above the panel: its name, its level, its pan and whether it is on.
public final class DevicePane extends HBox {

    private static final PseudoClass CHOSEN = PseudoClass.getPseudoClass("chosen");
    private static final PseudoClass OFF = PseudoClass.getPseudoClass("off");

    @FXML
    private Label numberLabel;
    @FXML
    private Button nameButton;
    @FXML
    private Button renameButton;
    @FXML
    private TextField nameField;
    @FXML
    private PanelToggle powerButton;
    @FXML
    private HBox nameBox;

    /// Ends the change of the name with a click beside the field: not everything there takes the focus.
    private final EventHandler<MouseEvent> outside = event -> {
        if (!(event.getTarget() instanceof final Node node) || !isInField(node)) {
            finishRename(true);
        }
    };

    private int device;
    private MainViewModel viewModel;

    /// Creates a device that is not connected.
    public DevicePane() {
        Fxml.loadInto(this);
        for (final var node : List.of(this.nameButton, this.renameButton)) {
            node.visibleProperty().bind(this.nameField.visibleProperty().not());
            node.managedProperty().bind(node.visibleProperty());
        }
        this.nameField.managedProperty().bind(this.nameField.visibleProperty());
        this.nameField.setOnAction(_ -> finishRename(true));
        this.nameField.focusedProperty().subscribe(focused -> {
            if (!focused) {
                finishRename(true);
            }
        });
        // before the window, where the key ends the full screen
        this.nameField.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                finishRename(false);
                event.consume();
            }
        });
    }

    /// Returns the style class with the color of a device.
    ///
    /// @param number the number of the device from 0
    static String styleClass(final int number) {
        return "device-" + (number + 1);
    }

    /// {@return the number of the device from 0}
    public int getDevice() {
        return this.device;
    }

    /// Sets which device it is.
    ///
    /// @param newDevice the number from 0
    public void setDevice(final int newDevice) {
        getStyleClass().remove(styleClass(this.device));
        this.device = newDevice;
        getStyleClass().add(styleClass(newDevice));
        this.numberLabel.setText(String.valueOf(newDevice + 1));
    }

    /// Connects the device. This is done once.
    ///
    /// @param newViewModel the state of the window
    /// @param narrow       whether there is little room: then the name needs that of the pencil
    void connect(final MainViewModel newViewModel, final ObservableBooleanValue narrow) {
        this.renameButton.visibleProperty().bind(this.nameButton.visibleProperty().and(Bindings.not(narrow)));
        this.viewModel = newViewModel;
        PanelControls.connect(this, newViewModel, this.device);
        this.powerButton.valueProperty().subscribe(on -> pseudoClassStateChanged(OFF, on.doubleValue() < 0.5));
        newViewModel.deviceProperty().subscribe(chosen ->
                pseudoClassStateChanged(CHOSEN, chosen.intValue() == this.device));
        newViewModel.pieceProperty().subscribe(this::show);
        newViewModel.lessons().stepProperty().subscribe(this::mark);
        this.nameButton.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                rename();
            }
        });
        // beside its controls
        addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getTarget() == this || event.getTarget() == this.nameBox) {
                handleChoose();
            }
        });
    }

    /// Lets the user change the name in place.
    @FXML
    void rename() {
        if (!this.nameField.isVisible()) {
            this.nameField.setText(this.nameButton.getText());
            this.nameField.setVisible(true);
            this.nameField.requestFocus();
            this.nameField.selectAll();
            getScene().addEventFilter(MouseEvent.MOUSE_PRESSED, this.outside);
        }
    }

    private void finishRename(final boolean accepted) {
        if (this.nameField.isVisible()) {
            getScene().removeEventFilter(MouseEvent.MOUSE_PRESSED, this.outside);
            final var focused = getScene().getFocusOwner() == this.nameField;
            this.nameField.setVisible(false);
            if (focused) {
                this.nameButton.requestFocus();
            }
            if (accepted) {
                this.viewModel.rename(this.device, this.nameField.getText());
            }
        }
    }

    private boolean isInField(final Node node) {
        return node == this.nameField || node.getParent() != null && isInField(node.getParent());
    }

    /// Marks what a step of the introduction is about, whichever device is chosen.
    private void mark(final Optional<LessonStep> step) {
        final var marks = step.map(shown -> shown.marks(this.device)).orElse(Marks.NONE);
        Hint.show(this, marks);
        Hint.mark(this.nameButton, step.filter(shown -> shown.device() == this.device), Place.DEVICE);
    }

    private void show(final Piece piece) {
        final var shown = piece.device(this.device);
        if (!shown.name().equals(this.nameButton.getText())) {
            // the name that is being changed belongs to another sound
            finishRename(false);
        }
        this.nameButton.setText(shown.name());
        this.nameButton.setAccessibleText(Messages.format("status.device", this.device + 1, shown.name()));
    }

    @FXML
    private void handleChoose() {
        this.viewModel.chooseDevice(this.device);
    }
}
