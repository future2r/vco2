package name.ulbricht.vco2.engine;

import name.ulbricht.vco2.dsp.DrumKit;
import name.ulbricht.vco2.dsp.Ensemble;
import name.ulbricht.vco2.dsp.Phaser;
import name.ulbricht.vco2.dsp.StringMachine;
import name.ulbricht.vco2.dsp.TapeEcho;
import name.ulbricht.vco2.patch.Control;

/// What stands beside the synthesizer: the strings go through the ensemble and the phaser, join the synthesizer and get
/// the echo with it; the rhythm joins at the end. Used by the render thread only.
final class Units {

    private final StringMachine strings;
    private final Ensemble ensemble;
    private final Phaser phaser;
    private final TapeEcho echo;
    private final DrumKit drums;
    private double phaserRate;
    private double echoTime;
    private double left;
    private double right;

    /// Creates the units.
    ///
    /// @param sampleRate the samples per second
    Units(final double sampleRate) {
        this.strings = new StringMachine(sampleRate);
        this.ensemble = new Ensemble(sampleRate);
        this.phaser = new Phaser(sampleRate);
        this.echo = new TapeEcho(sampleRate);
        this.drums = new DrumKit(sampleRate);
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

    /// Computes the next sample of both sides.
    ///
    /// @param synthesizerLeft  the left side of the synthesizer
    /// @param synthesizerRight the right side of the synthesizer
    /// @param tick             the tick of the bar that begins now, or [Transport#NONE]
    /// @param controls         the positions of the controls
    void next(final double synthesizerLeft, final double synthesizerRight, final int tick, final Controls controls) {
        final var level = controls.at(Control.STRINGS_ON);
        this.ensemble.next(level * this.strings.next(controls.at(Control.STRINGS_16), controls.at(Control.STRINGS_8),
                controls.at(Control.STRINGS_4)), controls.at(Control.STRINGS_ENSEMBLE));
        this.phaser.next(this.ensemble.left(), this.ensemble.right(), this.phaserRate,
                controls.at(Control.PHASER_COLOR), controls.at(Control.PHASER_ON));
        this.echo.next(synthesizerLeft + this.phaser.left(), synthesizerRight + this.phaser.right(), this.echoTime,
                controls.at(Control.ECHO_REPEAT), controls.at(Control.ECHO_MIX) * controls.at(Control.ECHO_ON));

        if (tick != Transport.NONE && controls.isOn(Control.RHYTHM_ON)) {
            Rhythm.play(tick, controls, this.drums);
        }
        final var rhythm = this.drums.next() * controls.at(Control.RHYTHM_LEVEL);
        this.left = this.echo.left() + rhythm;
        this.right = this.echo.right() + rhythm;
    }

    /// {@return the last sample of the left side}
    double left() {
        return this.left;
    }

    /// {@return the last sample of the right side}
    double right() {
        return this.right;
    }
}
