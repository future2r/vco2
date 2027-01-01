package name.ulbricht.vco2.dsp;

/// Turns octaves into factors. It keeps the last result, because most exponents stay the same for a long time.
public final class PowerOfTwo {

    private static final double LOG_2 = Math.log(2);

    private double exponent;
    private double power = 1;

    /// Creates a converter.
    public PowerOfTwo() {
        // 2 to the power of 0 is 1
    }

    /// Raises 2 to a power.
    ///
    /// @param newExponent the exponent
    /// @return the power
    public double of(final double newExponent) {
        if (newExponent != this.exponent) {
            this.exponent = newExponent;
            this.power = Math.exp(LOG_2 * newExponent);
        }
        return this.power;
    }
}
