package name.ulbricht.vco2.dsp;

import java.util.Arrays;
import java.util.function.DoubleSupplier;

/// A piece of a signal and what can be measured in it. The tests check the sound with it instead of with ears.
///
/// @param sampleRate the samples per second
/// @param samples    the samples
public record Signal(double sampleRate, double[] samples) {

    /// Records samples.
    public static Signal record(final double sampleRate, final double seconds, final DoubleSupplier source) {
        final var samples = new double[(int) Math.round(sampleRate * seconds)];
        for (var index = 0; index < samples.length; index++) {
            samples[index] = source.getAsDouble();
        }
        return new Signal(sampleRate, samples);
    }

    /// Returns the part between two times in seconds.
    public Signal part(final double from, final double to) {
        return new Signal(this.sampleRate, Arrays.copyOfRange(this.samples,
                (int) Math.round(from * this.sampleRate), (int) Math.round(to * this.sampleRate)));
    }

    /// Returns the largest distance from 0.
    public double peak() {
        var peak = 0.0;
        for (final var sample : this.samples) {
            if (!Double.isFinite(sample)) {
                return Double.NaN;
            }
            peak = Math.max(peak, Math.abs(sample));
        }
        return peak;
    }

    /// Returns the constant part.
    public double mean() {
        return Arrays.stream(this.samples).average().orElseThrow();
    }

    /// Returns the effective value.
    public double rms() {
        return Math.sqrt(Arrays.stream(this.samples).map(sample -> sample * sample).average().orElseThrow());
    }

    /// Returns the amplitude of one frequency (Goertzel algorithm with a Hann window).
    public double amplitude(final double frequency) {
        final var turn = 2 * Math.PI * frequency / this.sampleRate;
        final var factor = 2 * Math.cos(turn);
        var last = 0.0;
        var beforeLast = 0.0;
        for (var index = 0; index < this.samples.length; index++) {
            final var window = 1 - Math.cos(2 * Math.PI * (index + 0.5) / this.samples.length);
            final var next = this.samples[index] * window + factor * last - beforeLast;
            beforeLast = last;
            last = next;
        }
        final var power = last * last + beforeLast * beforeLast - factor * last * beforeLast;
        return 2 * Math.sqrt(Math.max(power, 0)) / this.samples.length;
    }

    /// Returns the strongest frequency from the whole spectrum.
    public double strongestFrequency() {
        final var spectrum = powerSpectrum();
        var best = 1;
        for (var bin = 2; bin < spectrum.length - 1; bin++) {
            if (spectrum[bin] > spectrum[best]) {
                best = bin;
            }
        }
        // the peak of a parabola through the logarithms of three neighbors
        final var left = Math.log(spectrum[best - 1] + 1e-300);
        final var middle = Math.log(spectrum[best] + 1e-300);
        final var right = Math.log(spectrum[best + 1] + 1e-300);
        final var offset = (left - right) / (2 * (left - 2 * middle + right));
        return (best + offset) * binWidth(spectrum);
    }

    /// Returns the power between two frequencies.
    public double power(final double from, final double to) {
        final var spectrum = powerSpectrum();
        final var width = binWidth(spectrum);
        var sum = 0.0;
        for (var bin = (int) Math.ceil(from / width); bin < Math.min(spectrum.length, to / width); bin++) {
            sum += spectrum[bin];
        }
        return sum;
    }

    /// Returns the part of the power up to a frequency that belongs to no multiple of a fundamental, in decibels.
    public double inharmonicPart(final double fundamental, final double limit) {
        final var spectrum = powerSpectrum();
        final var width = binWidth(spectrum);
        var all = 0.0;
        var inharmonic = 0.0;
        for (var bin = (int) (fundamental / 2 / width); bin < limit / width; bin++) {
            all += spectrum[bin];
            final var frequency = bin * width;
            if (Math.abs(frequency - Math.rint(frequency / fundamental) * fundamental) > 6 * width) {
                inharmonic += spectrum[bin];
            }
        }
        return decibels(Math.sqrt(inharmonic / all));
    }

    /// Converts a ratio of amplitudes to decibels.
    public static double decibels(final double ratio) {
        return 20 * Math.log10(ratio);
    }

    private double binWidth(final double[] spectrum) {
        return this.sampleRate / 2 / spectrum.length;
    }

    /// Returns the power of the frequencies from 0 to half the sample rate (FFT with a Blackman-Harris window over the
    /// largest power of two).
    public double[] powerSpectrum() {
        final var size = Integer.highestOneBit(this.samples.length);
        final var real = new double[size];
        final var imaginary = new double[size];
        for (var index = 0; index < size; index++) {
            final var turn = 2 * Math.PI * index / size;
            real[index] = this.samples[index] * (0.35875 - 0.48829 * Math.cos(turn) + 0.14128 * Math.cos(2 * turn)
                    - 0.01168 * Math.cos(3 * turn));
        }
        transform(real, imaginary);
        final var power = new double[size / 2];
        for (var bin = 0; bin < power.length; bin++) {
            power[bin] = (real[bin] * real[bin] + imaginary[bin] * imaginary[bin]) / size / size;
        }
        return power;
    }

    private static void transform(final double[] real, final double[] imaginary) {
        final var size = real.length;
        final var shift = Integer.numberOfLeadingZeros(size) + 1;
        for (var index = 0; index < size; index++) {
            final var other = Integer.reverse(index) >>> shift;
            if (other > index) {
                swap(real, index, other);
                swap(imaginary, index, other);
            }
        }
        for (var half = 1; half < size; half *= 2) {
            for (var offset = 0; offset < half; offset++) {
                final var cosine = Math.cos(Math.PI * offset / half);
                final var sine = -Math.sin(Math.PI * offset / half);
                for (var first = offset; first < size; first += 2 * half) {
                    final var second = first + half;
                    final var r = real[second] * cosine - imaginary[second] * sine;
                    final var i = real[second] * sine + imaginary[second] * cosine;
                    real[second] = real[first] - r;
                    imaginary[second] = imaginary[first] - i;
                    real[first] += r;
                    imaginary[first] += i;
                }
            }
        }
    }

    private static void swap(final double[] values, final int first, final int second) {
        final var value = values[first];
        values[first] = values[second];
        values[second] = value;
    }
}
