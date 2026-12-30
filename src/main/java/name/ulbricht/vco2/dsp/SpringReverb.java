package name.ulbricht.vco2.dsp;

import java.util.Arrays;

/// The reverberation of a spring tank: its springs blur every sound into a short chirp, throw it back and forth and
/// swallow the high frequencies.
public final class SpringReverb {

    /// How long the sound takes through each spring, in seconds. The ratios avoid common multiples.
    private static final double[] SPRING_TIMES = {0.0297, 0.0371, 0.0411, 0.0437};

    /// The time in seconds in which the reverberation falls by 60 dB.
    private static final double DECAY_TIME = 2.6;

    private static final double CUTOFF = 4200;

    /// How many all-pass filters blur the sound, and how strongly.
    private static final int BLURS = 24;
    private static final double BLUR = 0.62;

    private final double[] blurs = new double[BLURS];
    private final DelayLine[] springs = new DelayLine[SPRING_TIMES.length];
    private final double[] lengths = new double[SPRING_TIMES.length];
    private final double[] losses = new double[SPRING_TIMES.length];
    private final double[] damped = new double[SPRING_TIMES.length];
    private final double damping;
    private final DcBlocker blocker;

    /// Creates a tank at rest.
    ///
    /// @param sampleRate the samples per second
    public SpringReverb(final double sampleRate) {
        for (var spring = 0; spring < SPRING_TIMES.length; spring++) {
            this.lengths[spring] = Math.rint(SPRING_TIMES[spring] * sampleRate);
            this.springs[spring] = new DelayLine((int) this.lengths[spring]);
            this.losses[spring] = Math.pow(10, -3 * SPRING_TIMES[spring] / DECAY_TIME);
        }
        this.damping = 1 - Math.exp(-2 * Math.PI * CUTOFF / sampleRate);
        this.blocker = new DcBlocker(sampleRate);
    }

    /// Computes the next sample.
    ///
    /// @param input the dry signal
    /// @return the reverberation without the dry signal
    public double next(final double input) {
        var sum = 0.0;
        for (var spring = 0; spring < this.springs.length; spring++) {
            final var sample = this.springs[spring].read(this.lengths[spring] - 1);
            this.damped[spring] += (sample - this.damped[spring]) * this.damping;
            sum += this.damped[spring];
        }
        final var blurred = blur(this.blocker.next(input) + Silence.FLOOR);
        // every spring gets what the others return, without gaining or losing energy
        final var shared = sum * 2 / this.springs.length;
        for (var spring = 0; spring < this.springs.length; spring++) {
            this.springs[spring].write((blurred + shared - this.damped[spring]) * this.losses[spring]);
        }
        return sum / 2;
    }

    /// Lets the springs rest.
    public void clear() {
        Arrays.fill(this.blurs, 0);
        Arrays.fill(this.damped, 0);
        this.blocker.reset();
        for (final var spring : this.springs) {
            spring.clear();
        }
    }

    private double blur(final double input) {
        var sample = input;
        for (var index = 0; index < BLURS; index++) {
            final var output = this.blurs[index] - BLUR * sample;
            this.blurs[index] = sample + BLUR * output;
            sample = output;
        }
        return sample;
    }
}
