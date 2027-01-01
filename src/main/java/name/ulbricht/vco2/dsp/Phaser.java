package name.ulbricht.vco2.dsp;

/// A phaser with four stages: each one turns the phase of the signal around a frequency that wanders up and down. Mixed
/// with the original, two notches move through the spectrum.
public final class Phaser {

    private static final int STAGES = 4;

    private static final double LOWEST_FREQUENCY = 250;
    private static final double OCTAVES = 3.6;

    /// The part of the output that is led back at full color.
    private static final double MAX_FEEDBACK = 0.75;

    private final double sampleRate;
    private final double[] states = new double[2 * STAGES];

    /// The last output of the stages of each side.
    private final double[] turned = new double[2];
    private final double[] outputs = new double[2];
    private double phase;

    /// Creates the effect.
    ///
    /// @param sampleRate the samples per second
    public Phaser(final double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /// Computes the next sample of both sides.
    ///
    /// @param left   the left side
    /// @param right  the right side
    /// @param rate   how often the notches wander up and down per second
    /// @param color  how sharp they are, from 0 to 1
    /// @param amount 0 for the unchanged signal, 1 for the full effect
    public void next(final double left, final double right, final double rate, final double color,
            final double amount) {
        this.phase = Phase.wrap(this.phase + rate / this.sampleRate);
        final var sweep = 1 - Math.abs(2 * this.phase - 1);
        final var tangent = Math.tan(Math.PI * LOWEST_FREQUENCY * Math.exp(Math.log(2) * OCTAVES * sweep)
                / this.sampleRate);
        final var coefficient = (tangent - 1) / (tangent + 1);
        turn(0, left, coefficient, color, amount);
        turn(1, right, coefficient, color, amount);
    }

    private void turn(final int side, final double input, final double coefficient, final double color,
            final double amount) {
        var signal = Saturation.limit(input + this.turned[side] * color * MAX_FEEDBACK);
        final var direct = signal;
        for (var stage = side * STAGES; stage < (side + 1) * STAGES; stage++) {
            final var output = coefficient * signal + this.states[stage];
            this.states[stage] = Silence.settle(signal - coefficient * output, 0);
            signal = output;
        }
        this.turned[side] = signal;
        this.outputs[side] = input + ((direct + signal) / 2 - input) * amount;
    }

    /// {@return the last sample of the left side}
    public double left() {
        return this.outputs[0];
    }

    /// {@return the last sample of the right side}
    public double right() {
        return this.outputs[1];
    }
}
