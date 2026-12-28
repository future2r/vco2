package name.ulbricht.vco2.dsp;

/// Measures how loud a signal is.
public final class EnvelopeFollower {

    private static final double ATTACK_TIME = 0.005;
    private static final double RELEASE_TIME = 0.05;

    private final double attack;
    private final double release;
    private double level;

    /// Creates a follower.
    ///
    /// @param sampleRate the samples per second
    public EnvelopeFollower(final double sampleRate) {
        this.attack = 1 - Math.exp(-1 / (ATTACK_TIME * sampleRate));
        this.release = 1 - Math.exp(-1 / (RELEASE_TIME * sampleRate));
    }

    /// Computes the next level.
    ///
    /// @param input the signal
    /// @return about the peak value of the signal, never negative
    public double next(final double input) {
        final var distance = Math.abs(input) - this.level;
        this.level = Silence.settle(this.level + distance * (distance > 0 ? this.attack : this.release), 0);
        return this.level;
    }
}
