package name.ulbricht.vco2.engine;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLongArray;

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

    /// The part of the full scale that an audio signal of 1 volt reaches.
    private static final double OUTPUT_LEVEL = 0.2;

    /// Events of [EventQueue]: a MIDI note number, a released one below 0, or one of these.
    private static final int RELEASE = -1000;
    private static final int RELEASE_ALL = 1000;
    private static final int START = 1001;
    private static final int STOP = 1002;

    // written by the other thread
    private final AtomicLongArray positions = new AtomicLongArray(Control.values().length);
    private volatile Wiring wiring = new Wiring(Map.of());
    private final EventQueue events = new EventQueue();

    // used by the render thread
    private final Circuit circuit = new Circuit(2.0 * SAMPLE_RATE);
    private final Keyboard keyboard = new Keyboard();
    private final Decimator left = new Decimator();
    private final Decimator right = new Decimator();
    private Wiring connected;
    private int pending = EventQueue.NONE;
    private boolean start;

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
        this.positions.set(control.ordinal(), Double.doubleToRawLongBits(position));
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
        for (var control = 0; control < this.positions.length(); control++) {
            this.circuit.move(control, Double.longBitsToDouble(this.positions.get(control)));
        }
        handleEvents();
        this.circuit.beginBlock();

        final var volts = this.keyboard.volts();
        final var gate = this.keyboard.isHeld();
        var trigger = this.keyboard.takeTrigger();
        for (var index = 0; index < BLOCK; index++) {
            this.circuit.next(volts, gate, trigger, this.start);
            trigger = false;
            final var left1 = output(Jack.LEFT, Control.SPEAKER_LEFT);
            final var right1 = output(Jack.RIGHT, Control.SPEAKER_RIGHT);
            this.circuit.next(volts, gate, false, this.start);
            leftSamples[index] = finish(this.left.next(left1, output(Jack.LEFT, Control.SPEAKER_LEFT)));
            rightSamples[index] = finish(
                    this.right.next(right1, output(Jack.RIGHT, Control.SPEAKER_RIGHT)));
        }
        this.scope.write(leftSamples, rightSamples);
    }

    private double output(final Jack jack, final Control speaker) {
        return Saturation.limit(this.circuit.volts(jack) * this.circuit.position(speaker) * OUTPUT_LEVEL);
    }

    /// The filter of the decimator can exceed the limit a little.
    private static float finish(final double sample) {
        return (float) Math.clamp(sample, -1, 1);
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
                this.start = false;
            }
            case START -> this.start = true;
            case STOP -> this.start = false;
            default -> {
                if (event < 0) {
                    this.keyboard.release(event - RELEASE);
                } else {
                    this.keyboard.press(event);
                }
            }
        }
    }
}
