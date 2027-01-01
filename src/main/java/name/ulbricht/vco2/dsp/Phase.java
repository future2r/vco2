package name.ulbricht.vco2.dsp;

/// The position in a period, from 0 to 1.
final class Phase {

    private Phase() {
    }

    /// Takes the whole periods away. The remainder operator gives the same result, but takes longer.
    ///
    /// @param position the position, at least 0
    /// @return the position in the current period
    static double wrap(final double position) {
        return position - (int) position;
    }
}
