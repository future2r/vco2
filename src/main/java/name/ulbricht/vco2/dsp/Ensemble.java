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

    private static final int COPIES = 3;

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
        this.slowPhase = (this.slowPhase + SLOW_FREQUENCY / this.sampleRate) % 1;
        this.fastPhase = (this.fastPhase + FAST_FREQUENCY / this.sampleRate) % 1;
        final var middle = copy(1) * 0.7;
        this.left = input + (0.7 * (copy(0) + middle) - input) * amount;
        this.right = input + (0.7 * (copy(2) + middle) - input) * amount;
    }

    private double copy(final int number) {
        final var shift = (double) number / COPIES;
        final var delay = DELAY + SLOW_SWING * Math.sin(2 * Math.PI * (this.slowPhase + shift))
                + FAST_SWING * Math.sin(2 * Math.PI * (this.fastPhase + shift));
        return this.line.read(delay * this.sampleRate);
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
