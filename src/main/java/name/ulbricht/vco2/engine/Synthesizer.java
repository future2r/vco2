package name.ulbricht.vco2.engine;

import java.util.Map;

import name.ulbricht.vco2.dsp.Decimator;
import name.ulbricht.vco2.dsp.Saturation;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

/// One of the devices: the circuit with its keyboard, its sequencer and what stands beside it. The render thread uses
/// it, apart from [#positions()] and [#plug(Wiring)].
///
/// Inside, it computes with twice the sample rate, because modulated and distorted signals contain frequencies that
/// would otherwise be folded back into the audible range.
final class Synthesizer {

    /// The part of the full scale that an audio signal of 1 volt reaches.
    private static final double OUTPUT_LEVEL = 0.2;

    // written by the other thread
    private final Positions positions = new Positions();
    private volatile Wiring wiring = new Wiring(Map.of());

    private final Circuit circuit;
    private final Keyboard keyboard = new Keyboard();
    private final Decimator left = new Decimator();
    private final Decimator right = new Decimator();
    private final Controls controls = new Controls(Engine.SAMPLE_RATE, Control.STRINGS_ON, Control.DEVICE_PAN);
    private final Units units = new Units(Engine.SAMPLE_RATE);
    private final Sequencer sequencer = new Sequencer();
    private Wiring connected;
    private boolean start;

    /// Whether the pitch comes from the sequencer. After it has stopped, the last tone fades out with its pitch.
    private boolean sequenced;

    /// Whether it is switched off and has faded out. It costs no time then.
    private boolean resting = true;

    /// Creates a device.
    ///
    /// @param number the number of the device, so that no two of them have the same noise
    Synthesizer(final int number) {
        this.circuit = new Circuit(2.0 * Engine.SAMPLE_RATE, number);
    }

    /// {@return the positions of the controls, to be moved by another thread}
    Positions positions() {
        return this.positions;
    }

    /// Plugs the cables, from another thread.
    ///
    /// @param newWiring the connections
    void plug(final Wiring newWiring) {
        this.wiring = newWiring;
    }

    /// Presses a key.
    ///
    /// @param key the MIDI note number
    void press(final int key) {
        this.keyboard.press(key);
        this.units.strings().press(key);
    }

    /// Releases a key.
    ///
    /// @param key the MIDI note number
    void release(final int key) {
        this.keyboard.release(key);
        this.units.strings().release(key);
    }

    /// Releases all keys and the button for the manual start.
    void releaseAll() {
        this.keyboard.releaseAll();
        this.units.strings().releaseAll();
        this.start = false;
    }

    /// Presses or releases the button for the manual start.
    ///
    /// @param held whether it is held
    void setManualStart(final boolean held) {
        this.start = held;
    }

    /// Computes the next block.
    ///
    /// @param ticks    for every sample the tick of the bar that begins with it, or [Transport#NONE]
    /// @param running  whether the sequencers run
    /// @param leftSum  gets the left side added
    /// @param rightSum gets the right side added
    void render(final int[] ticks, final boolean running, final double[] leftSum, final double[] rightSum) {
        this.controls.move(this.positions);
        final var trigger = this.keyboard.takeTrigger();
        if (!wakeUp()) {
            return;
        }
        final var newWiring = this.wiring;
        if (newWiring != this.connected) {
            this.connected = newWiring;
            this.circuit.connect(newWiring);
        }
        this.circuit.move(this.positions);
        this.circuit.beginBlock();
        this.units.beginBlock(this.controls);

        final var sequencing = running && this.controls.isOn(Control.DEVICE_SEQUENCED);
        if (!sequencing) {
            this.sequencer.stop();
        }
        this.sequenced = sequencing || this.sequenced && !this.keyboard.isHeld();
        play(ticks, sequencing, trigger && !sequencing, leftSum, rightSum);
    }

    /// Finds out whether there is something to compute. When a device is switched on again, the rest of what it played
    /// long ago must not be heard.
    private boolean wakeUp() {
        if (!this.controls.isOn(Control.DEVICE_ON) && this.controls.at(Control.DEVICE_ON) == 0) {
            this.resting = true;
            this.sequencer.stop();
            return false;
        }
        if (this.resting) {
            this.resting = false;
            this.circuit.silence();
            this.left.clear();
            this.right.clear();
            this.units.silence();
        }
        return true;
    }

    private void play(final int[] ticks, final boolean sequencing, final boolean keyTrigger, final double[] leftSum,
            final double[] rightSum) {
        var trigger = keyTrigger;
        for (var index = 0; index < ticks.length; index++) {
            if (sequencing && ticks[index] != Transport.NONE) {
                trigger = this.sequencer.next(ticks[index], this.controls);
            }
            final var volts = this.sequenced ? this.sequencer.volts() : this.keyboard.volts();
            final var gate = sequencing ? this.sequencer.isHeld() : this.keyboard.isHeld();
            this.circuit.next(volts, gate, trigger, this.start);
            trigger = false;
            final var left1 = output(Jack.LEFT, Control.SPEAKER_LEFT);
            final var right1 = output(Jack.RIGHT, Control.SPEAKER_RIGHT);
            this.circuit.next(volts, gate, false, this.start);
            this.controls.follow();
            this.units.next(this.left.next(left1, output(Jack.LEFT, Control.SPEAKER_LEFT)),
                    this.right.next(right1, output(Jack.RIGHT, Control.SPEAKER_RIGHT)), this.controls);
            final var level = level();
            final var pan = this.controls.at(Control.DEVICE_PAN);
            leftSum[index] += this.units.left() * level * Math.min(1, 2 * (1 - pan));
            rightSum[index] += this.units.right() * level * Math.min(1, 2 * pan);
        }
    }

    private double output(final Jack jack, final Control speaker) {
        return Saturation.limit(this.circuit.volts(jack) * this.circuit.position(speaker) * OUTPUT_LEVEL);
    }

    /// At its initial position, the level leaves the sound as it is; the end of the scale doubles it.
    private double level() {
        final var position = this.controls.at(Control.DEVICE_LEVEL) / Control.DEVICE_LEVEL.initial();
        return position * position * this.controls.at(Control.DEVICE_ON);
    }
}
