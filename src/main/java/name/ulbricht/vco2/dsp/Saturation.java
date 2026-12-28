package name.ulbricht.vco2.dsp;

/// The soft limit of an analog stage.
public final class Saturation {

    private Saturation() {
    }

    /// Limits a value softly to -1 to 1; small values stay nearly unchanged. An approximation of the hyperbolic
    /// tangent that is much faster than [Math#tanh(double)].
    ///
    /// @param value the value
    /// @return the limited value
    public static double limit(final double value) {
        final var x = Math.clamp(value, -3, 3);
        return x * (27 + x * x) / (27 + 9 * x * x);
    }
}
