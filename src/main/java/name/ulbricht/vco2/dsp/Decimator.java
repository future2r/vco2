package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// Halves the sample rate of a signal. Everything that would be folded back into the audible range is removed before.
public final class Decimator {

    /// The number of coefficients on each side of the middle one.
    private static final int REACH = 47;

    private final double[] coefficients = new double[2 * REACH + 1];
    private final double[] samples = new double[2 * REACH + 1];
    private int position;

    /// Creates a decimator.
    public Decimator() {
        var sum = 0.0;
        for (var index = 0; index < this.coefficients.length; index++) {
            final var distance = index - REACH;
            final var ideal = distance == 0 ? 0.5 : Math.sin(Math.PI * distance / 2) / (Math.PI * distance);
            // the Blackman window
            final var turn = 2 * Math.PI * (index + 1) / (this.coefficients.length + 1);
            this.coefficients[index] = ideal * (0.42 - 0.5 * Math.cos(turn) + 0.08 * Math.cos(2 * turn));
            sum += this.coefficients[index];
        }
        for (var index = 0; index < this.coefficients.length; index++) {
            this.coefficients[index] /= sum;
        }
    }

    /// Forgets the last samples.
    public void clear() {
        Arrays.fill(this.samples, 0);
    }

    /// Turns two samples into one.
    ///
    /// @param first  the first sample
    /// @param second the second sample
    /// @return the sample at half the rate
    public double next(final double first, final double second) {
        write(first);
        write(second);
        var sum = 0.0;
        var index = this.position;
        for (final var coefficient : this.coefficients) {
            index = index + 1 == this.samples.length ? 0 : index + 1;
            sum += coefficient * this.samples[index];
        }
        return sum;
    }

    private void write(final double sample) {
        this.position = this.position + 1 == this.samples.length ? 0 : this.position + 1;
        this.samples[this.position] = sample;
    }
}
