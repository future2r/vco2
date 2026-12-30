package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// Measures how loud the frequencies of a sound are. The frequencies are evenly spaced for the ear: every one is higher
/// than the one before by the same interval.
public final class Spectrum {

    /// How many samples are measured at once, a power of two. More would tell the low frequencies apart better, but
    /// blur the time.
    public static final int SIZE = 8192;

    /// The level of silence in decibels.
    public static final double SILENCE = -200;

    private final double[] window = new double[SIZE];
    private final double[] cosines = new double[SIZE / 2];
    private final double[] sines = new double[SIZE / 2];
    private final double[] real = new double[SIZE];
    private final double[] imaginary = new double[SIZE];

    /// The levels of the whole range from 0 Hertz to half the sample rate.
    private final double[] bins = new double[SIZE / 2];

    /// The position of every frequency in the bins, which is seldom a whole number, and of the limits between them.
    private final double[] centers;
    private final double[] limits;

    /// Creates a measurement.
    ///
    /// @param sampleRate the samples per second
    /// @param lowest     the lowest frequency in Hertz
    /// @param highest    the highest frequency in Hertz, less than half the sample rate
    /// @param count      the number of frequencies, at least 2
    public Spectrum(final double sampleRate, final double lowest, final double highest, final int count) {
        for (var index = 0; index < SIZE; index++) {
            this.window[index] = 0.5 - 0.5 * Math.cos(2 * Math.PI * index / SIZE);
        }
        for (var index = 0; index < SIZE / 2; index++) {
            this.cosines[index] = Math.cos(2 * Math.PI * index / SIZE);
            this.sines[index] = -Math.sin(2 * Math.PI * index / SIZE);
        }
        this.centers = new double[count];
        this.limits = new double[count + 1];
        final var first = lowest * SIZE / sampleRate;
        for (var index = 0; index < count; index++) {
            this.centers[index] = first * Math.pow(highest / lowest, index / (count - 1.0));
        }
        for (var index = 0; index <= count; index++) {
            this.limits[index] = first * Math.pow(highest / lowest, (index - 0.5) / (count - 1));
        }
    }

    /// Measures a sound.
    ///
    /// @param samples [#SIZE] samples
    /// @param levels  gets the level of every frequency in decibels; a sine wave between -1 and 1 has 0 decibels
    public void measure(final float[] samples, final double[] levels) {
        final var shift = Integer.numberOfLeadingZeros(SIZE) + 1;
        for (var index = 0; index < SIZE; index++) {
            this.real[Integer.reverse(index) >>> shift] = samples[index] * this.window[index];
        }
        Arrays.fill(this.imaginary, 0);
        transform();
        for (var bin = 0; bin < this.bins.length; bin++) {
            // the window takes half of the level, the negative frequencies another half
            final var amplitude = Math.hypot(this.real[bin], this.imaginary[bin]) * 4 / SIZE;
            this.bins[bin] = Math.max(SILENCE, 20 * Math.log10(amplitude));
        }
        for (var index = 0; index < this.centers.length; index++) {
            levels[index] = level(index);
        }
    }

    /// Returns the highest level around a frequency.
    private double level(final int index) {
        final var center = this.centers[index];
        final var below = (int) center;
        var level = this.bins[below] + (center - below) * (this.bins[below + 1] - this.bins[below]);
        for (var bin = (int) Math.ceil(this.limits[index]); bin < this.limits[index + 1]; bin++) {
            level = Math.max(level, this.bins[bin]);
        }
        return level;
    }

    /// The fast Fourier transform of the samples, which are already in the order of the reversed bits.
    private void transform() {
        for (var half = 1; half < SIZE; half *= 2) {
            final var stride = SIZE / 2 / half;
            for (var start = 0; start < SIZE; start += 2 * half) {
                for (var index = 0; index < half; index++) {
                    final var cosine = this.cosines[index * stride];
                    final var sine = this.sines[index * stride];
                    final var upper = start + index;
                    final var lower = upper + half;
                    final var x = this.real[lower] * cosine - this.imaginary[lower] * sine;
                    final var y = this.real[lower] * sine + this.imaginary[lower] * cosine;
                    this.real[lower] = this.real[upper] - x;
                    this.imaginary[lower] = this.imaginary[upper] - y;
                    this.real[upper] += x;
                    this.imaginary[upper] += y;
                }
            }
        }
    }
}
