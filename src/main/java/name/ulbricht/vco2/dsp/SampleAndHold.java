package name.ulbricht.vco2.dsp;

/// Takes a sample of its input at every beat of a clock and holds it until the next one.
public final class SampleAndHold {

    private boolean high;
    private double value;

    /// Creates a sample and hold that holds 0.
    public SampleAndHold() {
        // nothing to prepare
    }

    /// Computes the next value.
    ///
    /// @param input the signal to take samples of
    /// @param clock whether the clock is high; a sample is taken when it rises
    /// @return the value held
    public double next(final double input, final boolean clock) {
        if (clock && !this.high) {
            this.value = input;
        }
        this.high = clock;
        return this.value;
    }
}
