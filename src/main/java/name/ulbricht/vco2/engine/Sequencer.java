package name.ulbricht.vco2.engine;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Scale;

/// Plays the 16 steps of a bar in place of the keyboard.
final class Sequencer {

    private static final int TICKS = Transport.BAR / Engine.STEPS;

    /// The ticks of a step during which its key is held.
    private static final int HELD = 2;

    private double volts;
    private boolean gate;
    private int step = -1;

    /// Goes on to the next tick.
    ///
    /// @param tick     the tick of the bar
    /// @param controls the positions of the steps
    /// @return whether a tone begins
    boolean next(final int tick, final Controls controls) {
        this.step = tick / TICKS;
        final var part = tick % TICKS;
        if (part == 0) {
            this.gate = controls.isOn(Control.gate(this.step));
            // the end of the tone before keeps its pitch
            if (this.gate) {
                this.volts = Scale.STEP.toValue(controls.target(Control.step(this.step))) / 12;
            }
        } else if (part == HELD) {
            this.gate = false;
        }
        return this.gate && part == 0;
    }

    /// Releases the key of the current step.
    void stop() {
        this.gate = false;
        this.step = -1;
    }

    /// {@return the voltage of the last tone, one volt per octave above the lowest key}
    double volts() {
        return this.volts;
    }

    /// {@return whether the tone is held}
    boolean isHeld() {
        return this.gate;
    }

    /// {@return the current step from 0, or -1 while the sequencer stands}
    int step() {
        return this.step;
    }
}
