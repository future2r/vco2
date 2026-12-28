package name.ulbricht.vco2.dsp;

/// Keeps signals that fade away from ending in denormal numbers, the tiniest ones a computer knows. Processors compute
/// them many times slower than others, and a fading signal would stay there forever.
final class Silence {

    /// An inaudible value that is added to the input of blocks with a feedback, so that they fade down to it.
    static final double FLOOR = 1e-18;

    private Silence() {
    }

    /// Lets a value reach what it approaches.
    ///
    /// @param value  the value
    /// @param target what it approaches
    /// @return the target if the value is hardly different, else the value
    static double settle(final double value, final double target) {
        return Math.abs(value - target) < FLOOR ? target : value;
    }
}
