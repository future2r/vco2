package name.ulbricht.vco2.view;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Region;

import name.ulbricht.vco2.patch.Control;

/// A switch with two or three positions. Every click moves it to the next one.
public final class PanelSwitch extends Button implements PanelControl {

    /// How far the lever moves.
    private static final double WAY = 11;

    private final DoubleProperty value = new SimpleDoubleProperty(this, "value");
    private final Region lever = new Region();
    private Control control = Control.GATE_KEYBOARD;
    private boolean upward;

    /// Creates a switch without a purpose; the FXML file sets it.
    public PanelSwitch() {
        getStyleClass().add("panel-switch");
        this.lever.getStyleClass().add("lever");
        setGraphic(this.lever);
        setOnAction(_ -> moveOn());
        this.value.subscribe(this::moveLever);
    }

    private void moveOn() {
        final var last = this.control.scale().positions() - 1;
        final var position = Math.rint(this.value.get() * last);
        this.value.set(position >= last ? 0 : (position + 1) / last);
    }

    private void moveLever() {
        this.lever.setTranslateY(((this.upward ? 1 - this.value.get() : this.value.get()) - 0.5) * WAY);
    }

    /// {@return the control that is moved}
    @Override
    public Control getControl() {
        return this.control;
    }

    /// Sets the control that is moved.
    ///
    /// @param newControl the control
    public void setControl(final Control newControl) {
        this.control = newControl;
        this.value.set(newControl.initial());
        setAccessibleText(newControl.label());
        setTooltip(new Tooltip(newControl.label()));
    }

    /// {@return whether the last position is at the top}
    public boolean isUpward() {
        return this.upward;
    }

    /// Sets whether the last position is at the top.
    ///
    /// @param newUpward whether it is
    public void setUpward(final boolean newUpward) {
        this.upward = newUpward;
        moveLever();
    }

    /// Returns the position of the control.
    ///
    /// @return the property, from 0 to 1
    @Override
    public DoubleProperty valueProperty() {
        return this.value;
    }
}
