package name.ulbricht.vco2.dsp;

/// An echo from a loop of tape: every repetition is duller and a little distorted, the speed is never quite even, and a
/// new speed is reached with a howl.
public final class TapeEcho {

    /// The longest time between two repetitions in seconds.
    public static final double MAX_TIME = 0.8;

    /// The corner frequency in Hertz above which the tape loses the tone.
    private static final double CORNER = 3200;

    private static final double WOW_FREQUENCY = 0.7;
    private static final double WOW = 0.0004;

    /// The time constant in seconds with which the motor follows the control.
    private static final double INERTIA = 0.25;

    /// The part of the signal that is recorded again at the end of the scale.
    private static final double MAX_FEEDBACK = 0.92;

    private final double sampleRate;
    private final double lowPass;
    private final Lag speed;
    private final DelayLine leftTape;
    private final DelayLine rightTape;
    private double phase;
    private double leftTone;
    private double rightTone;
    private double left;
    private double right;
    private boolean moving;

    /// Creates an echo with an empty tape.
    ///
    /// @param sampleRate the samples per second
    public TapeEcho(final double sampleRate) {
        this.sampleRate = sampleRate;
        this.lowPass = 1 - Math.exp(-2 * Math.PI * CORNER / sampleRate);
        this.speed = new Lag(sampleRate);
        final var length = (int) Math.ceil((MAX_TIME + WOW) * sampleRate) + 1;
        this.leftTape = new DelayLine(length);
        this.rightTape = new DelayLine(length);
    }

    /// Computes the next sample of both sides.
    ///
    /// @param inputLeft  the left side
    /// @param inputRight the right side
    /// @param time       the time between two repetitions in seconds, up to [#MAX_TIME]
    /// @param repeat     how long the echo lasts, from 0 for one repetition to 1
    /// @param mix        the level of the echo, from 0 to 1
    public void next(final double inputLeft, final double inputRight, final double time, final double repeat,
            final double mix) {
        if (!this.moving) {
            this.moving = true;
            this.speed.reset(time);
        }
        this.phase = Phase.wrap(this.phase + WOW_FREQUENCY / this.sampleRate);
        final var delay = this.speed.next(time, INERTIA) + WOW / 2 * (1 + Math.sin(2 * Math.PI * this.phase));
        final var samples = Math.max(0, delay * this.sampleRate - 1);
        final var feedback = repeat * MAX_FEEDBACK;
        this.leftTone = tone(this.leftTone, this.leftTape.read(samples));
        this.rightTone = tone(this.rightTone, this.rightTape.read(samples));
        this.leftTape.write(Saturation.limit(inputLeft + this.leftTone * feedback));
        this.rightTape.write(Saturation.limit(inputRight + this.rightTone * feedback));
        this.left = inputLeft + this.leftTone * mix;
        this.right = inputRight + this.rightTone * mix;
    }

    private double tone(final double before, final double sample) {
        return Silence.settle(before + (sample - before) * this.lowPass, 0);
    }

    /// Erases the tape.
    public void clear() {
        this.leftTape.clear();
        this.rightTape.clear();
        this.leftTone = 0;
        this.rightTone = 0;
    }

    /// {@return the last sample of the left side}
    public double left() {
        return this.left;
    }

    /// {@return the last sample of the right side}
    public double right() {
        return this.right;
    }
}
