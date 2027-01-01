package name.ulbricht.vco2.dsp;

/// Turns one voice into many: three copies whose delays swing slowly and quickly against each other, spread over both
/// sides.
public final class Ensemble {

    private static final double SLOW_FREQUENCY = 0.6;
    private static final double FAST_FREQUENCY = 6.1;

    /// Delay and swing in seconds.
    private static final double DELAY = 0.008;
    private static final double SLOW_SWING = 0.0022;
    private static final double FAST_SWING = 0.0003;

    /// The sine and cosine of a third of a turn, by which the swings of the copies are apart.
    private static final double THIRD_SINE = Math.sqrt(3) / 2;
    private static final double THIRD_COSINE = -0.5;

    private final double sampleRate;
    private final DelayLine line;
    private double slowPhase;
    private double fastPhase;
    private double left;
    private double right;

    /// Creates the effect.
    ///
    /// @param sampleRate the samples per second
    public Ensemble(final double sampleRate) {
        this.sampleRate = sampleRate;
        this.line = new DelayLine((int) Math.ceil((DELAY + SLOW_SWING + FAST_SWING) * sampleRate) + 1);
    }

    /// Forgets the voice.
    public void clear() {
        this.line.clear();
    }

    /// Computes the next sample of both sides.
    ///
    /// @param input  the voice
    /// @param amount 0 for the unchanged voice, 1 for the full effect
    public void next(final double input, final double amount) {
        this.line.write(input);
        this.slowPhase = Phase.wrap(this.slowPhase + SLOW_FREQUENCY / this.sampleRate);
        this.fastPhase = Phase.wrap(this.fastPhase + FAST_FREQUENCY / this.sampleRate);
        final var slow = 2 * Math.PI * this.slowPhase;
        final var fast = 2 * Math.PI * this.fastPhase;
        // the swing of the first copy, and how far the others are beside it
        final var swing = SLOW_SWING * Math.sin(slow) + FAST_SWING * Math.sin(fast);
        final var aside = THIRD_SINE * (SLOW_SWING * Math.cos(slow) + FAST_SWING * Math.cos(fast));
        final var middle = copy(THIRD_COSINE * swing + aside) * 0.7;
        this.left = input + (0.7 * (copy(swing) + middle) - input) * amount;
        this.right = input + (0.7 * (copy(THIRD_COSINE * swing - aside) + middle) - input) * amount;
    }

    private double copy(final double swing) {
        return this.line.read((DELAY + swing) * this.sampleRate);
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
