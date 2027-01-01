package name.ulbricht.vco2.dsp;

/// A resonant low-pass with four stages, which falls off by 24 dB per octave. Its input stage saturates, so that it
/// oscillates on its own at high resonance without growing beyond all limits.
public final class LadderFilter {

    /// The resonance from which on the filter oscillates, as a value for [#next(double, double, double)].
    public static final double OSCILLATION = 0.8;

    private static final double MIN_FREQUENCY = 5;
    private static final double MAX_FREQUENCY = 20_000;

    /// The feedback at full resonance; from 4 on, the filter oscillates.
    private static final double MAX_FEEDBACK = 4 / OSCILLATION;

    private final double angle;

    /// The last corner frequency and what follows from it. It is kept, because the tangent takes long.
    private double corner;
    private double tangent;

    // what each stage holds
    private double stage1;
    private double stage2;
    private double stage3;
    private double stage4;

    /// Creates a filter.
    ///
    /// @param sampleRate the samples per second
    public LadderFilter(final double sampleRate) {
        this.angle = Math.PI / sampleRate;
        this.corner = MIN_FREQUENCY;
        this.tangent = Math.tan(this.angle * MIN_FREQUENCY);
    }

    /// Computes the next sample.
    ///
    /// @param input     the sample to filter; from about 1 on, it is distorted
    /// @param frequency the corner frequency in Hertz
    /// @param resonance the resonance from 0 to 1
    /// @return the filtered sample
    public double next(final double input, final double frequency, final double resonance) {
        if (frequency != this.corner) {
            this.corner = frequency;
            this.tangent = Math.tan(this.angle * Saturation.clip(frequency, MIN_FREQUENCY, MAX_FREQUENCY));
        }
        final var g = this.tangent;
        final var gain = g / (1 + g);
        final var feedback = MAX_FEEDBACK * Saturation.clip(resonance, 0, 1);

        // the output of the last stage depends on the input, which depends on that output: solve for the input
        final var held = (((this.stage1 * gain + this.stage2) * gain + this.stage3) * gain + this.stage4) / (1 + g);
        final var squared = gain * gain;
        final var difference = input + Silence.FLOOR - feedback * held;
        final var driven = Saturation.limit(difference / (1 + feedback * squared * squared));

        final var change1 = (driven - this.stage1) * gain;
        final var output1 = this.stage1 + change1;
        this.stage1 = output1 + change1;
        final var change2 = (output1 - this.stage2) * gain;
        final var output2 = this.stage2 + change2;
        this.stage2 = output2 + change2;
        final var change3 = (output2 - this.stage3) * gain;
        final var output3 = this.stage3 + change3;
        this.stage3 = output3 + change3;
        final var change4 = (output3 - this.stage4) * gain;
        final var output4 = this.stage4 + change4;
        this.stage4 = output4 + change4;
        return output4;
    }
}
