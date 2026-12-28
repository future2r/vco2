package name.ulbricht.vco2.engine;

/// Divides the time into ticks. A bar has 48 of them, which gives sixteenths as well as triplets.
final class Transport {

    /// The ticks of a bar.
    static final int BAR = 48;

    /// The result of [#next(double)] between two ticks.
    static final int NONE = -1;

    private static final int TICKS_PER_BEAT = 12;

    private final double sampleRate;

    /// How much of the current tick is left.
    private double rest;
    private int tick = NONE;

    /// Creates a transport that begins with the first tick of a bar.
    ///
    /// @param sampleRate the samples per second
    Transport(final double sampleRate) {
        this.sampleRate = sampleRate;
    }

    /// Goes back to the beginning of the bar.
    void reset() {
        this.rest = 0;
        this.tick = NONE;
    }

    /// Goes on by one sample.
    ///
    /// @param tempo the beats per minute
    /// @return the tick of the bar that begins now, or [#NONE]
    int next(final double tempo) {
        this.rest -= tempo / 60 * TICKS_PER_BEAT / this.sampleRate;
        if (this.rest > 0) {
            return NONE;
        }
        this.rest += 1;
        this.tick = (this.tick + 1) % BAR;
        return this.tick;
    }
}
