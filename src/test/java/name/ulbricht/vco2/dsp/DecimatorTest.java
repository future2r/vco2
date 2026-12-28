package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DecimatorTest {

    @Test
    void audibleFrequenciesPass() {
        for (final var frequency : new double[] {50, 1000, 10_000, 18_000}) {
            assertEquals(0, Signal.decibels(halve(frequency).amplitude(frequency)), 0.1);
        }
    }

    @Test
    void whatWouldFoldBackIsRemoved() {
        for (final var frequency : new double[] {29_000, 35_000, 47_000}) {
            final var level = Signal.decibels(halve(frequency).peak());
            assertTrue(level < -70, frequency + " Hz " + level + " dB");
        }
    }

    private static Signal halve(final double frequency) {
        final var decimator = new Decimator();
        final var turn = 2 * Math.PI * frequency / 96_000;
        final var index = new int[1];
        return Signal.record(48_000, 0.6, () -> {
            final var first = Math.sin(turn * index[0]++);
            return decimator.next(first, Math.sin(turn * index[0]++));
        }).part(0.1, 0.6);
    }
}
