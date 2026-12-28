package name.ulbricht.vco2.dsp;

/// A clock whose signal is high in the first half of its period.
public final class Clock {

    private final double sampleRate;
    private double phase;

    /// Creates a clock.
    ///
    /// @param sampleRate the samples per second
    public Clock(final double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /// Computes the next state.
    ///
    /// @param frequency the periods per second
    /// @return whether the signal is high
    public boolean next(final double frequency) {
        this.phase += frequency / this.sampleRate;
        this.phase -= Math.floor(this.phase);
        return this.phase < 0.5;
    }
}
