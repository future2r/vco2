package name.ulbricht.vco2.engine;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import name.ulbricht.vco2.dsp.DrumKit;
import name.ulbricht.vco2.dsp.Saturation;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

/// Plays a piece. One thread turns the controls and plays the keys, another one takes the sound with
/// [#render(float\[\], float\[\])].
public final class Engine {

    /// The samples per second.
    public static final int SAMPLE_RATE = 48_000;

    /// How many samples are rendered at once. This is also how exactly the keys are timed: 2.7 milliseconds.
    public static final int BLOCK = 128;

    /// The number of steps of a sequencer.
    public static final int STEPS = 16;

    /// The kinds of events for [EventQueue]. The number of the device and the key are added.
    private static final int PRESS = 1 << 16;
    private static final int RELEASE = 2 << 16;
    private static final int RELEASE_ALL = 3 << 16;
    private static final int START = 4 << 16;
    private static final int STOP = 5 << 16;
    private static final int RUN = 6 << 16;
    private static final int HALT = 7 << 16;
    private static final int KIND = ~0xFFFF;
    private static final int DEVICE_SHIFT = 8;
    private static final int KEY = 0xFF;

    /// The level from which on the output is limited softly.
    private static final double SOFT_LIMIT = 0.8;

    // written by the other thread
    private final Positions positions = new Positions();
    private final EventQueue events = new EventQueue();
    private volatile Recording recording;

    // used by the render thread
    private final Synthesizer[] devices = new Synthesizer[Piece.DEVICES];
    private final Controls controls = new Controls(SAMPLE_RATE, Control.RHYTHM_ON, Control.TEMPO);
    private final DrumKit drums = new DrumKit(SAMPLE_RATE);
    private final Transport transport = new Transport(SAMPLE_RATE);
    private final int[] ticks = new int[BLOCK];
    private final double[] leftSum = new double[BLOCK];
    private final double[] rightSum = new double[BLOCK];
    private int pending = EventQueue.NONE;
    private boolean running;

    private volatile int step = -1;

    private final ScopeBuffer scope = new ScopeBuffer();

    /// Creates an engine whose first device has the initial patch.
    public Engine() {
        for (var number = 0; number < this.devices.length; number++) {
            this.devices[number] = new Synthesizer(number);
        }
        load(Piece.of(Patch.INITIAL));
    }

    /// Sets all controls and cables. The keys stay as they are; the held chords have to be pressed.
    ///
    /// @param piece the piece
    public void load(final Piece piece) {
        piece.common().forEach((control, position) -> move(0, control, position));
        for (var number = 0; number < Piece.DEVICES; number++) {
            final var device = number;
            final var patch = piece.device(number).patch();
            patch.positions().forEach((control, position) -> move(device, control, position));
            connect(device, patch.cables());
        }
    }

    /// Moves a control.
    ///
    /// @param device   the number of the device from 0; does not matter for a shared control
    /// @param control  the control
    /// @param position the position from 0 to 1
    public void move(final int device, final Control control, final double position) {
        (control.isCommon() ? this.positions : this.devices[device].positions()).set(control, position);
    }

    /// Plugs the cables of a device.
    ///
    /// @param device the number of the device from 0
    /// @param cables all its cables, from input to output
    public void connect(final int device, final Map<Jack, Jack> cables) {
        this.devices[device].plug(new Wiring(cables));
    }

    /// Presses a key.
    ///
    /// @param device the number of the device from 0
    /// @param key    the MIDI note number, from 0 to 127
    public void press(final int device, final int key) {
        write(PRESS, device, key);
    }

    /// Releases a key.
    ///
    /// @param device the number of the device from 0
    /// @param key    the MIDI note number, from 0 to 127
    public void release(final int device, final int key) {
        write(RELEASE, device, key);
    }

    /// Releases all keys of a device and its button for the manual start.
    ///
    /// @param device the number of the device from 0
    public void releaseAll(final int device) {
        write(RELEASE_ALL, device, 0);
    }

    /// Presses or releases the button that starts the envelopes of a device by hand.
    ///
    /// @param device the number of the device from 0
    /// @param held   whether it is held
    public void setManualStart(final int device, final boolean held) {
        write(held ? START : STOP, device, 0);
    }

    /// Starts the sequencers and the rhythm with the first step, or stops them. While they run, a sequencer takes the
    /// place of the keyboard at every device that has [Control#DEVICE_SEQUENCED] on.
    ///
    /// @param isRunning whether they run
    public void setRunning(final boolean isRunning) {
        write(isRunning ? RUN : HALT, 0, 0);
    }

    private void write(final int kind, final int device, final int key) {
        this.events.write(kind + (device << DEVICE_SHIFT) + key);
    }

    /// {@return the step the sequencers play, from 0, or -1 while they stand}
    public int step() {
        return this.step;
    }

    /// {@return the samples played last}
    public ScopeBuffer scope() {
        return this.scope;
    }

    /// Passes everything that is played on to a recording from now on.
    ///
    /// @param newRecording the recording, or empty to end it
    void record(final Optional<Recording> newRecording) {
        this.recording = newRecording.orElse(null);
    }

    /// Computes the next samples. Only the render thread calls this.
    ///
    /// @param left  gets [#BLOCK] samples between -1 and 1 for the left speaker
    /// @param right gets the ones for the right speaker
    public void render(final float[] left, final float[] right) {
        handleEvents();
        this.controls.move(this.positions);
        findTicks();
        Arrays.fill(this.leftSum, 0);
        Arrays.fill(this.rightSum, 0);
        for (final var device : this.devices) {
            device.render(this.ticks, this.running, this.leftSum, this.rightSum);
        }
        for (var index = 0; index < BLOCK; index++) {
            final var rhythm = beat(this.ticks[index]);
            left[index] = finish(this.leftSum[index] + rhythm);
            right[index] = finish(this.rightSum[index] + rhythm);
        }
        this.scope.write(left, right);
        final var current = this.recording;
        if (current != null) {
            current.write(left, right);
        }
    }

    private void findTicks() {
        final var tempo = this.controls.value(Control.TEMPO);
        var current = this.running ? this.step : -1;
        for (var index = 0; index < BLOCK; index++) {
            this.ticks[index] = this.running ? this.transport.next(tempo) : Transport.NONE;
            if (this.ticks[index] != Transport.NONE) {
                current = this.ticks[index] * STEPS / Transport.BAR;
            }
        }
        this.step = current;
    }

    private double beat(final int tick) {
        this.controls.follow();
        if (tick != Transport.NONE && this.controls.isOn(Control.RHYTHM_ON)) {
            Rhythm.play(tick, this.controls, this.drums);
        }
        return this.drums.next() * this.controls.at(Control.RHYTHM_LEVEL);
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
            final var kind = event & KIND;
            final var ends = kind == RELEASE || kind == RELEASE_ALL || kind == STOP;
            if (ends && pressed) {
                this.pending = event;
                return;
            }
            pressed |= !ends;
            handle(kind, this.devices[(event & ~KIND) >> DEVICE_SHIFT], event & KEY);
            event = this.events.read();
        }
    }

    private void handle(final int kind, final Synthesizer device, final int key) {
        switch (kind) {
            case PRESS -> device.press(key);
            case RELEASE -> device.release(key);
            case RELEASE_ALL -> device.releaseAll();
            case START -> device.setManualStart(true);
            case STOP -> device.setManualStart(false);
            case RUN -> {
                this.running = true;
                this.transport.reset();
            }
            case HALT -> this.running = false;
            default -> throw new IllegalStateException("Unknown event");
        }
    }
}
