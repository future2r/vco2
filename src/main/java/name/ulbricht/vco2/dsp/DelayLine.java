package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// Keeps the last samples of a signal.
public final class DelayLine {

    private final double[] samples;
    private int position;

    /// Creates an empty line.
    ///
    /// @param length the longest delay in samples
    public DelayLine(final int length) {
        // reading between two samples needs one more
        this.samples = new double[length + 2];
    }

    /// Appends a sample.
    ///
    /// @param sample the sample
    public void write(final double sample) {
        this.position = this.position + 1 == this.samples.length ? 0 : this.position + 1;
        this.samples[this.position] = sample;
    }

    /// Returns an earlier sample.
    ///
    /// @param delay how many samples ago it was written, 0 for the last one; between two samples it is interpolated
    /// @return the sample
    public double read(final double delay) {
        final var whole = (int) delay;
        final var first = read(whole);
        return first + (read(whole + 1) - first) * (delay - whole);
    }

    /// Returns an earlier sample.
    ///
    /// @param delay how many samples ago it was written, 0 for the last one
    /// @return the sample
    public double read(final int delay) {
        final var index = this.position - delay;
        return this.samples[index < 0 ? index + this.samples.length : index];
    }

    /// Forgets all samples.
    public void clear() {
        Arrays.fill(this.samples, 0);
    }
}
