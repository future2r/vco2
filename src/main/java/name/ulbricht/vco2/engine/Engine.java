package name.ulbricht.vco2.engine;

import java.util.Map;

import name.ulbricht.vco2.dsp.Decimator;
import name.ulbricht.vco2.dsp.Saturation;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;

/// Plays a patch. One thread turns the controls and plays the keys, another one takes the sound with
/// [#render(float\[\], float\[\])].
///
/// Inside, it computes with twice the sample rate, because modulated and distorted signals contain frequencies that
/// would otherwise be folded back into the audible range.
public final class Engine {

    /// The samples per second.
    public static final int SAMPLE_RATE = 48_000;

    /// How many samples are rendered at once. This is also how exactly the keys are timed: 2.7 milliseconds.
    public static final int BLOCK = 128;

    /// The number of steps of the sequencer.
    public static final int STEPS = 16;

    /// The part of the full scale that an audio signal of 1 volt reaches.
    private static final double OUTPUT_LEVEL = 0.2;

    /// Events of [EventQueue]: a MIDI note number, a released one below 0, or one of these.
    private static final int RELEASE = -1000;
    private static final int RELEASE_ALL = 1000;
    private static final int START = 1001;
    private static final int STOP = 1002;
    private static final int START_SEQUENCER = 1003;
    private static final int STOP_SEQUENCER = 1004;

    /// The level from which on the output is limited softly.
    private static final double SOFT_LIMIT = 0.8;

    // written by the other thread
    private final Positions positions = new Positions();
    private volatile Wiring wiring = new Wiring(Map.of());
    private final EventQueue events = new EventQueue();

    // used by the render thread
    private final Circuit circuit = new Circuit(2.0 * SAMPLE_RATE);
    private final Keyboard keyboard = new Keyboard();
    private final Decimator left = new Decimator();
    private final Decimator right = new Decimator();
    private final Controls unitControls = new Controls(SAMPLE_RATE, Control.STRINGS_ON, Control.GATE_16);
    private final Units units = new Units(SAMPLE_RATE);
    private final Transport transport = new Transport(SAMPLE_RATE);
    private final Sequencer sequencer = new Sequencer();
    private Wiring connected;
    private int pending = EventQueue.NONE;
    private boolean start;
    private boolean sequencing;
    private boolean drumming;

    /// Whether the pitch comes from the sequencer. After it has stopped, the last tone fades out with its pitch.
    private boolean sequenced;

    private volatile int step = -1;

    private final ScopeBuffer scope = new ScopeBuffer();

    /// Creates an engine with the initial patch.
    public Engine() {
        load(Patch.INITIAL);
    }

    /// Sets all controls and cables.
    ///
    /// @param patch the patch
    public void load(final Patch patch) {
        patch.positions().forEach(this::move);
        connect(patch.cables());
    }

    /// Moves a control.
    ///
    /// @param control  the control
    /// @param position the position from 0 to 1
    public void move(final Control control, final double position) {
        this.positions.set(control, position);
    }

    /// Plugs the cables.
    ///
    /// @param cables all cables, from input to output
    public void connect(final Map<Jack, Jack> cables) {
        this.wiring = new Wiring(cables);
    }

    /// Presses a key.
    ///
    /// @param key the MIDI note number, from 0 to 127
    public void press(final int key) {
        this.events.write(key);
    }

    /// Releases a key.
    ///
    /// @param key the MIDI note number, from 0 to 127
    public void release(final int key) {
        this.events.write(RELEASE + key);
    }

    /// Releases all keys and the button for the manual start.
    public void releaseAll() {
        this.events.write(RELEASE_ALL);
    }

    /// Presses or releases the button that starts the envelopes by hand.
    ///
    /// @param held whether it is held
    public void setManualStart(final boolean held) {
        this.events.write(held ? START : STOP);
    }

    /// Starts the sequencer with its first step, or stops it. While it runs, it takes the place of the keyboard.
    ///
    /// @param running whether it runs
    public void setSequencerRunning(final boolean running) {
        this.events.write(running ? START_SEQUENCER : STOP_SEQUENCER);
    }

    /// {@return the step the sequencer plays, from 0, or -1 while it stands}
    public int step() {
        return this.step;
    }

    /// {@return the samples played last}
    public ScopeBuffer scope() {
        return this.scope;
    }

    /// Computes the next samples. Only the render thread calls this.
    ///
    /// @param leftSamples  gets [#BLOCK] samples between -1 and 1 for the left speaker
    /// @param rightSamples gets the ones for the right speaker
    public void render(final float[] leftSamples, final float[] rightSamples) {
        final var newWiring = this.wiring;
        if (newWiring != this.connected) {
            this.connected = newWiring;
            this.circuit.connect(newWiring);
        }
        this.circuit.move(this.positions);
        this.unitControls.move(this.positions);
        handleEvents();
        this.circuit.beginBlock();
        this.units.beginBlock(this.unitControls);
        startRhythm();
        final var tempo = this.unitControls.value(Control.TEMPO);

        final var keyTrigger = this.keyboard.takeTrigger();
        this.sequenced = this.sequencing || this.sequenced && !this.keyboard.isHeld();
        var trigger = keyTrigger && !this.sequencing;
        for (var index = 0; index < BLOCK; index++) {
            final var tick = this.sequencing || this.drumming ? this.transport.next(tempo) : Transport.NONE;
            if (this.sequencing && tick != Transport.NONE) {
                trigger = this.sequencer.next(tick, this.unitControls);
            }
            final var volts = this.sequenced ? this.sequencer.volts() : this.keyboard.volts();
            final var gate = this.sequencing ? this.sequencer.isHeld() : this.keyboard.isHeld();
            this.circuit.next(volts, gate, trigger, this.start);
            trigger = false;
            final var left1 = output(Jack.LEFT, Control.SPEAKER_LEFT);
            final var right1 = output(Jack.RIGHT, Control.SPEAKER_RIGHT);
            this.circuit.next(volts, gate, false, this.start);
            this.unitControls.follow();
            this.units.next(this.left.next(left1, output(Jack.LEFT, Control.SPEAKER_LEFT)),
                    this.right.next(right1, output(Jack.RIGHT, Control.SPEAKER_RIGHT)), tick, this.unitControls);
            leftSamples[index] = finish(this.units.left());
            rightSamples[index] = finish(this.units.right());
        }
        this.step = this.sequencer.step();
        this.scope.write(leftSamples, rightSamples);
    }

    /// The rhythm begins with a bar; if the sequencer already runs, it joins in.
    private void startRhythm() {
        final var on = this.unitControls.isOn(Control.RHYTHM_ON);
        if (on && !this.drumming && !this.sequencing) {
            this.transport.reset();
        }
        this.drumming = on;
    }

    private double output(final Jack jack, final Control speaker) {
        return Saturation.limit(this.circuit.volts(jack) * this.circuit.position(speaker) * OUTPUT_LEVEL);
    }

    /// Limits the sum of all instruments.
    private static float finish(final double sample) {
        final var excess = Math.abs(sample) - SOFT_LIMIT;
        final var room = 1 - SOFT_LIMIT;
        return (float) (excess <= 0 ? sample
                : Math.copySign(SOFT_LIMIT + room * Saturation.limit(excess / room), sample));
    }

    /// Applies what has happened at the keyboard. A key that is pressed and released within one block would never
    /// sound: its release and everything behind it wait for the next block.
    private void handleEvents() {
        var pressed = false;
        var event = this.pending != EventQueue.NONE ? this.pending : this.events.read();
        this.pending = EventQueue.NONE;
        while (event != EventQueue.NONE) {
            final var ends = event < 0 || event == RELEASE_ALL || event == STOP;
            if (ends && pressed) {
                this.pending = event;
                return;
            }
            pressed |= !ends;
            handle(event);
            event = this.events.read();
        }
    }

    private void handle(final int event) {
        switch (event) {
            case RELEASE_ALL -> {
                this.keyboard.releaseAll();
                this.units.strings().releaseAll();
                this.start = false;
            }
            case START -> this.start = true;
            case STOP -> this.start = false;
            case START_SEQUENCER -> {
                this.sequencing = true;
                this.transport.reset();
            }
            case STOP_SEQUENCER -> {
                this.sequencing = false;
                this.sequencer.stop();
            }
            default -> {
                if (event < 0) {
                    this.keyboard.release(event - RELEASE);
                    this.units.strings().release(event - RELEASE);
                } else {
                    this.keyboard.press(event);
                    this.units.strings().press(event);
                }
            }
        }
    }
}
