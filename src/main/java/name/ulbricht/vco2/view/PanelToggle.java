package name.ulbricht.vco2.view;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;

import name.ulbricht.vco2.patch.Control;

/// A lighted button that moves a control between its ends.
public final class PanelToggle extends ToggleButton implements PanelControl {

    private final DoubleProperty value = new SimpleDoubleProperty(this, "value");
    private Control control = Control.KEYBOARD_FIXED;

    /// Creates a button without a purpose; the FXML file sets it.
    public PanelToggle() {
        getStyleClass().add("panel-toggle");
        this.value.subscribe(position -> setSelected(position.doubleValue() > 0.5));
        setOnAction(_ -> this.value.set(isSelected() ? 1 : 0));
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

    /// Returns the position of the control.
    ///
    /// @return the property, 0 or 1
    @Override
    public DoubleProperty valueProperty() {
        return this.value;
    }
}
