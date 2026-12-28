package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NoiseTest {

    private static final double RATE = 96_000;

    @Test
    void theColorsFallOffAsTheyShould() {
        // the power per octave: doubles in white noise, stays in pink noise and halves in brown noise
        assertEquals(3, perOctave(1), 0.4);
        assertEquals(0, perOctave(0.5), 0.7);
        assertEquals(-3, perOctave(0), 0.7);
    }

    @Test
    void theColorsAreEquallyLoudAndWithoutConstantPart() {
        for (final var color : new double[] {0, 0.5, 1}) {
            final var signal = play(color, 3);
            assertEquals(0.35, signal.rms(), 0.1);
            assertEquals(0, signal.mean(), 0.05);
            assertTrue(signal.peak() < 2, "peak " + signal.peak());
        }
    }

    @Test
    void theSameSeedGivesTheSameNoise() {
        assertArrayEquals(play(0.7, 5).samples(), play(0.7, 5).samples());
        assertTrue(play(0.7, 0).peak() > 0);
    }

    /// Returns how much the power of an octave differs from that of the octave below, in decibels.
    private static double perOctave(final double color) {
        final var signal = play(color, 11);
        return 10 * Math.log10(signal.power(3200, 6400) / signal.power(200, 400)) / 4;
    }

    private static Signal play(final double color, final long seed) {
        final var noise = new Noise(RATE, seed);
        return Signal.record(RATE, 6, () -> noise.next(color));
    }
}
