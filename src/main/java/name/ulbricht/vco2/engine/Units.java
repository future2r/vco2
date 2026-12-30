package name.ulbricht.vco2.engine;

import name.ulbricht.vco2.dsp.Ensemble;
import name.ulbricht.vco2.dsp.Phaser;
import name.ulbricht.vco2.dsp.StringMachine;
import name.ulbricht.vco2.dsp.TapeEcho;
import name.ulbricht.vco2.patch.Control;

/// What stands beside the synthesizer: the strings go through the ensemble and the phaser, join the synthesizer and get
/// the echo with it. Used by the render thread only.
final class Units {

    private final StringMachine strings;
    private final Ensemble ensemble;
    private final Phaser phaser;
    private final TapeEcho echo;
    private double phaserRate;
    private double echoTime;

    /// Creates the units.
    ///
    /// @param sampleRate the samples per second
    Units(final double sampleRate) {
        this.strings = new StringMachine(sampleRate);
        this.ensemble = new Ensemble(sampleRate);
        this.phaser = new Phaser(sampleRate);
        this.echo = new TapeEcho(sampleRate);
    }

    /// {@return the string machine, which the keyboard plays}
    StringMachine strings() {
        return this.strings;
    }

    /// Prepares what does not have to follow the controls sample by sample.
    ///
    /// @param controls the positions of the controls
    void beginBlock(final Controls controls) {
        this.strings.setTimes(controls.value(Control.STRINGS_ATTACK), controls.value(Control.STRINGS_RELEASE));
        this.phaserRate = controls.value(Control.PHASER_RATE);
        this.echoTime = controls.value(Control.ECHO_TIME);
    }

    /// Forgets what the strings and their effects still hold.
    void silence() {
        this.strings.silence();
        this.ensemble.clear();
        this.echo.clear();
    }

    /// Computes the next sample of both sides.
    ///
    /// @param synthesizerLeft  the left side of the synthesizer
    /// @param synthesizerRight the right side of the synthesizer
    /// @param controls         the positions of the controls
    void next(final double synthesizerLeft, final double synthesizerRight, final Controls controls) {
        final var level = controls.at(Control.STRINGS_ON);
        this.ensemble.next(level * this.strings.next(controls.at(Control.STRINGS_16), controls.at(Control.STRINGS_8),
                controls.at(Control.STRINGS_4)), controls.at(Control.STRINGS_ENSEMBLE));
        this.phaser.next(this.ensemble.left(), this.ensemble.right(), this.phaserRate,
                controls.at(Control.PHASER_COLOR), controls.at(Control.PHASER_ON));
        this.echo.next(synthesizerLeft + this.phaser.left(), synthesizerRight + this.phaser.right(), this.echoTime,
                controls.at(Control.ECHO_REPEAT), controls.at(Control.ECHO_MIX) * controls.at(Control.ECHO_ON));
    }

    /// {@return the last sample of the left side}
    double left() {
        return this.echo.left();
    }

    /// {@return the last sample of the right side}
    double right() {
        return this.echo.right();
    }
}
