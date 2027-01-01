package name.ulbricht.vco2.dsp;

/// The limits of a signal.
public final class Saturation {

    private Saturation() {
    }

    /// Limits a value softly to -1 to 1; small values stay nearly unchanged. An approximation of the hyperbolic
    /// tangent that is much faster than [Math#tanh(double)].
    ///
    /// @param value the value
    /// @return the limited value
    public static double limit(final double value) {
        final var x = clip(value, -3, 3);
        return x * (27 + x * x) / (27 + 9 * x * x);
    }

    /// Cuts off what is outside a range. Without the checks of [Math#clamp(double, double, double)], it is faster on
    /// processors that have no instruction for them.
    ///
    /// @param value the value
    /// @param min   the lowest result
    /// @param max   the highest result
    /// @return the value or the nearest end of the range
    public static double clip(final double value, final double min, final double max) {
        if (value < min) {
            return min;
        }
        return value > max ? max : value;
    }
}
