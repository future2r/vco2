package name.ulbricht.vco2.engine;

import name.ulbricht.vco2.patch.Control;

/// The positions of some controls for the render thread. They follow the hand within some milliseconds, so that nothing
/// crackles.
final class Controls {

    /// The time constant in seconds.
    private static final double LAG = 0.004;

    /// The distance at which a control has reached its target. Its remaining step is inaudible.
    private static final double NEAR = 1e-7;

    private final int first;
    private final double factor;
    private final double[] targets;
    private final double[] positions;

    /// Whether a control is still on its way.
    private boolean moving;

    /// Creates the controls, all at 0.
    ///
    /// @param sampleRate how often per second [#follow()] is called
    /// @param first      the first control
    /// @param last       the last control
    Controls(final double sampleRate, final Control first, final Control last) {
        this.first = first.ordinal();
        this.factor = 1 - Math.exp(-1 / (LAG * sampleRate));
        final var count = last.ordinal() - this.first + 1;
        this.targets = new double[count];
        this.positions = new double[count];
    }

    /// Takes over where the controls are now.
    ///
    /// @param source the positions of all controls
    void move(final Positions source) {
        for (var index = 0; index < this.targets.length; index++) {
            this.targets[index] = source.get(this.first + index);
            this.moving |= this.targets[index] != this.positions[index];
        }
    }

    /// Moves all controls a little towards their targets.
    void follow() {
        if (!this.moving) {
            return;
        }
        var left = false;
        for (var index = 0; index < this.positions.length; index++) {
            final var distance = this.targets[index] - this.positions[index];
            // arriving exactly keeps denormal numbers away, which the processor computes slowly
            this.positions[index] = Math.abs(distance) < NEAR ? this.targets[index]
                    : this.positions[index] + distance * this.factor;
            left |= this.positions[index] != this.targets[index];
        }
        this.moving = left;
    }

    /// Returns where a control is on its way.
    ///
    /// @param control the control
    /// @return the position from 0 to 1
    double at(final Control control) {
        return this.positions[control.ordinal() - this.first];
    }

    /// Returns where a control goes.
    ///
    /// @param control the control
    /// @return the position from 0 to 1
    double target(final Control control) {
        return this.targets[control.ordinal() - this.first];
    }

    /// Returns what the target of a control means.
    ///
    /// @param control the control
    /// @return the value on its scale
    double value(final Control control) {
        return control.scale().toValue(target(control));
    }

    /// Returns whether a switch is on.
    ///
    /// @param control the switch
    /// @return whether it is on
    boolean isOn(final Control control) {
        return target(control) > 0.5;
    }
}
