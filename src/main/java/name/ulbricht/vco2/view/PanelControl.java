package name.ulbricht.vco2.view;

import javafx.beans.property.DoubleProperty;

import name.ulbricht.vco2.patch.Control;

/// What moves a control of the front panel.
interface PanelControl {

    /// Returns the control that is moved.
    Control getControl();

    /// Returns the position of the control, from 0 to 1.
    DoubleProperty valueProperty();
}
