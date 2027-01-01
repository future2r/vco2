package name.ulbricht.vco2.dsp;

/// An oscillator with all wave forms at once, each between -1 and 1. The steps of sawtooth and pulse and the
/// corners of the triangle are smoothed (PolyBLEP, PolyBLAMP), because sharp ones would fold inharmonic tones back into
/// the audible range.
public final class Oscillator {

    /// The highest frequency as a part of the sample rate.
    private static final double MAX_INCREMENT = 0.4;

    private final double sampleRate;

    /// The position in the period, from 0 to 1.
    private double phase;

    private double sawtooth;
    private double pulse;
    private double square;
    private double triangle;
    private double sine;

    /// Creates an oscillator.
    ///
    /// @param sampleRate the samples per second
    public Oscillator(final double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /// Computes the next sample of every wave form.
    ///
    /// @param frequency  the frequency in Hertz
    /// @param pulseWidth the part of the period in which the pulse is high, from 0 to 1
    public void next(final double frequency, final double pulseWidth) {
        final var increment = Saturation.clip(frequency / this.sampleRate, 0, MAX_INCREMENT);
        this.phase += increment;
        if (this.phase >= 1) {
            this.phase -= 1;
        }

        final var step = smooth(this.phase, increment);
        this.sawtooth = 2 * this.phase - 1 - step;
        this.pulse = pulse(pulseWidth, step, increment);
        this.square = pulse(0.5, step, increment);
        this.triangle = 1 - 4 * Math.abs(this.phase - 0.5) + 4 * increment
                * (round(this.phase, increment) - round(Phase.wrap(this.phase + 0.5), increment));
        this.sine = Math.sin(2 * Math.PI * this.phase);
    }

    /// Returns a smoothed rising sawtooth.
    ///
    /// @param position  the position in the period, from 0 to 1
    /// @param increment the part of the period that one sample takes
    static double sawtooth(final double position, final double increment) {
        return 2 * position - 1 - smooth(position, increment);
    }

    private double pulse(final double width, final double step, final double increment) {
        final var fall = this.phase < width ? this.phase - width + 1 : this.phase - width;
        return (this.phase < width ? 1 : -1) + step - smooth(fall, increment);
    }

    /// Returns the difference between a smoothed and a sharp step upwards at the start of the period.
    private static double smooth(final double position, final double increment) {
        if (position < increment) {
            final var distance = position / increment;
            return 2 * distance - distance * distance - 1;
        }
        if (position > 1 - increment) {
            final var distance = (position - 1) / increment;
            return distance * distance + 2 * distance + 1;
        }
        return 0;
    }

    /// Returns the difference between a rounded and a sharp lower corner at the start of the period.
    private static double round(final double position, final double increment) {
        if (position < increment) {
            final var distance = 1 - position / increment;
            return distance * distance * distance / 3;
        }
        if (position > 1 - increment) {
            final var distance = (position - 1) / increment + 1;
            return distance * distance * distance / 3;
        }
        return 0;
    }

    /// {@return the rising sawtooth}
    public double sawtooth() {
        return this.sawtooth;
    }

    /// {@return the pulse with the given width}
    public double pulse() {
        return this.pulse;
    }

    /// {@return the pulse that is high in half of the period}
    public double square() {
        return this.square;
    }

    /// {@return the triangle}
    public double triangle() {
        return this.triangle;
    }

    /// {@return the sine}
    public double sine() {
        return this.sine;
    }
}
