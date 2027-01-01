package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// Halves the sample rate of a signal. Everything that would be folded back into the audible range is removed before.
public final class Decimator {

    /// The number of coefficients on each side of the middle one.
    private static final int REACH = 47;

    private static final int LENGTH = 2 * REACH + 1;

    /// The coefficients at the distances 1, 3, 5 and so on from the middle one. They are the same on both sides; those
    /// at even distances are 0.
    private final double[] coefficients = new double[(REACH + 1) / 2];
    private final double middle;

    /// The last samples, stored twice in a row, so that they can always be read without a gap.
    private final double[] samples = new double[2 * LENGTH];

    /// Where the oldest sample is.
    private int position;

    /// Creates a decimator.
    public Decimator() {
        var sum = 0.5;
        for (var index = 0; index < this.coefficients.length; index++) {
            final var distance = 2 * index + 1;
            final var ideal = Math.sin(Math.PI * distance / 2) / (Math.PI * distance);
            // the Blackman window
            final var turn = Math.PI * distance / (REACH + 1);
            this.coefficients[index] = ideal * (0.42 + 0.5 * Math.cos(turn) + 0.08 * Math.cos(2 * turn));
            sum += 2 * this.coefficients[index];
        }
        for (var index = 0; index < this.coefficients.length; index++) {
            this.coefficients[index] /= sum;
        }
        this.middle = 0.5 / sum;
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
        final var center = this.position + REACH;
        var sum = this.middle * this.samples[center];
        for (var index = 0; index < this.coefficients.length; index++) {
            final var distance = 2 * index + 1;
            sum += this.coefficients[index] * (this.samples[center - distance] + this.samples[center + distance]);
        }
        return sum;
    }

    private void write(final double sample) {
        this.samples[this.position] = sample;
        this.samples[this.position + LENGTH] = sample;
        this.position = this.position + 1 == LENGTH ? 0 : this.position + 1;
    }
}
