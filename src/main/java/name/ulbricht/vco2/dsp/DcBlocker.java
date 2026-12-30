package name.ulbricht.vco2.dsp;

/// Removes the constant part of a signal, like the capacitor at an audio input.
public final class DcBlocker {

    private static final double FREQUENCY = 5;

    private final double factor;
    private double constant;

    /// Creates a blocker.
    ///
    /// @param sampleRate the samples per second
    public DcBlocker(final double sampleRate) {
        this.factor = 1 - Math.exp(-2 * Math.PI * FREQUENCY / sampleRate);
    }

    /// Begins again, as after a long silence.
    public void reset() {
        this.constant = 0;
    }

    /// Computes the next sample.
    ///
    /// @param input the signal
    /// @return the signal around 0
    public double next(final double input) {
        this.constant = Silence.settle(this.constant + (input - this.constant) * this.factor, input);
        return input - this.constant;
    }
}
