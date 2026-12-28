package name.ulbricht.vco2.engine;

import java.util.concurrent.atomic.AtomicLongArray;

import name.ulbricht.vco2.patch.Control;

/// Hands the positions of the controls from one thread to another one.
final class Positions {

    private final AtomicLongArray positions = new AtomicLongArray(Control.values().length);

    /// Moves a control.
    ///
    /// @param control  the control
    /// @param position the position from 0 to 1
    void set(final Control control, final double position) {
        this.positions.set(control.ordinal(), Double.doubleToRawLongBits(position));
    }

    /// Returns where a control is.
    ///
    /// @param control the number of the control
    /// @return the position from 0 to 1
    double get(final int control) {
        return Double.longBitsToDouble(this.positions.get(control));
    }
}
