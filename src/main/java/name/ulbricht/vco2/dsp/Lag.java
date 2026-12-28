package name.ulbricht.vco2.dsp;

/// Lets a value follow another one with a delay, like a capacitor that is charged through a resistor.
public final class Lag {

    private final double sampleRate;
    private double time = -1;
    private double factor;
    private double value;

    /// Creates a lag that starts at 0.
    ///
    /// @param sampleRate the samples per second
    public Lag(final double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /// Computes the next value.
    ///
    /// @param target   the value to follow
    /// @param constant the time in seconds in which about 63 percent of the way are covered
    /// @return the value
    public double next(final double target, final double constant) {
        if (constant != this.time) {
            this.time = constant;
            this.factor = constant * this.sampleRate <= 1 ? 1 : 1 - Math.exp(-1 / (constant * this.sampleRate));
        }
        this.value = Silence.settle(this.value + (target - this.value) * this.factor, target);
        return this.value;
    }

    /// Jumps to a value.
    ///
    /// @param target the value
    public void reset(final double target) {
        this.value = target;
    }
}
