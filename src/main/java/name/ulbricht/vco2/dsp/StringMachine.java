package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// The tones of an electronic string orchestra: every key has its own sawtooth waves in three octaves, so that
/// chords can be played. The octaves are divided from one wave and therefore never drift apart.
public final class StringMachine {

    /// The number of MIDI notes.
    private static final int KEYS = 128;

    /// The level of one wave. Six keys with all octaves stay below the limit.
    private static final double LEVEL = 0.12;

    /// The level from which on a released key is silent.
    private static final double SILENT = 1e-5;

    /// Two low-passes with this corner frequency in Hertz take the sharpness of the sawtooth.
    private static final double CORNER = 3500;

    private final double sampleRate;
    private final double lowPass;
    private final DcBlocker blocker;

    /// The period of the lowest octave of every key, as a part of the sample rate, and the position in it.
    private final double[] increments = new double[KEYS];
    private final double[] phases = new double[KEYS];
    private final double[] levels = new double[KEYS];
    private final boolean[] held = new boolean[KEYS];

    /// The keys that are held or still fade away, and how many there are. Only they are computed.
    private final int[] sounding = new int[KEYS];
    private final boolean[] listed = new boolean[KEYS];
    private int count;

    private double attack = 1;
    private double release = 1;
    private double first;
    private double second;

    /// Creates a silent orchestra.
    ///
    /// @param sampleRate the samples per second
    public StringMachine(final double sampleRate) {
        this.sampleRate = sampleRate;
        this.lowPass = 1 - Math.exp(-2 * Math.PI * CORNER / sampleRate);
        this.blocker = new DcBlocker(sampleRate);
        for (var key = 0; key < KEYS; key++) {
            this.increments[key] = 220 * Math.pow(2, (key - 69) / 12.0) / sampleRate;
            // different starts, so that the waves of a chord do not begin with a click
            this.phases[key] = key * 0.618 % 1;
        }
    }

    /// Sets how fast the tones come and go.
    ///
    /// @param attackTime  the time in seconds in which a tone rises
    /// @param releaseTime the time in seconds in which it falls nearly silent
    public void setTimes(final double attackTime, final double releaseTime) {
        this.attack = 1 / (attackTime * this.sampleRate);
        this.release = 1 - Math.exp(-5 / (releaseTime * this.sampleRate));
    }

    /// Presses a key.
    ///
    /// @param key the MIDI note number
    public void press(final int key) {
        this.held[key] = true;
        if (!this.listed[key]) {
            this.listed[key] = true;
            this.sounding[this.count++] = key;
        }
    }

    /// Releases a key.
    ///
    /// @param key the MIDI note number
    public void release(final int key) {
        this.held[key] = false;
    }

    /// Releases all keys.
    public void releaseAll() {
        for (var key = 0; key < KEYS; key++) {
            this.held[key] = false;
        }
    }

    /// Lets the tones of all keys fall silent at once. Those of held keys begin again.
    public void silence() {
        Arrays.fill(this.levels, 0);
        this.blocker.reset();
        this.first = 0;
        this.second = 0;
    }

    /// Computes the next sample.
    ///
    /// @param level16 the level of the octave below the keys, from 0 to 1
    /// @param level8  the level of the octave of the keys
    /// @param level4  the level of the octave above
    /// @return the sample, between -1 and 1
    public double next(final double level16, final double level8, final double level4) {
        var sum = 0.0;
        var kept = 0;
        for (var index = 0; index < this.count; index++) {
            final var key = this.sounding[index];
            if (this.held[key]) {
                this.levels[key] = Math.min(1, this.levels[key] + this.attack);
            } else if (this.levels[key] > 0) {
                this.levels[key] -= this.levels[key] * this.release;
                if (this.levels[key] < SILENT) {
                    this.levels[key] = 0;
                }
            }
            if (this.levels[key] > 0) {
                final var increment = this.increments[key];
                final var phase = Phase.wrap(this.phases[key] + increment);
                this.phases[key] = phase;
                sum += this.levels[key] * (level16 * Oscillator.sawtooth(phase, increment)
                        + level8 * Oscillator.sawtooth(Phase.wrap(phase * 2), increment * 2)
                        + level4 * Oscillator.sawtooth(Phase.wrap(phase * 4), increment * 4));
            }
            if (this.held[key] || this.levels[key] > 0) {
                this.sounding[kept++] = key;
            } else {
                this.listed[key] = false;
            }
        }
        this.count = kept;
        this.first = Silence.settle(this.first + (sum * LEVEL - this.first) * this.lowPass, 0);
        this.second = Silence.settle(this.second + (this.first - this.second) * this.lowPass, 0);
        return Saturation.limit(this.blocker.next(this.second));
    }
}
