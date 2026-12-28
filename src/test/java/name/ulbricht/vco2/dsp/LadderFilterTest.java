package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LadderFilterTest {

    private static final double RATE = 96_000;

    @Test
    void lowFrequenciesPassAndHighOnesFallBy24DecibelsPerOctave() {
        assertEquals(0, gain(50, 1000, 0), 0.2);
        // four stages with 3 dB each
        assertEquals(-12, gain(1000, 1000, 0), 0.3);
        assertEquals(-24, gain(8000, 500, 0) - gain(4000, 500, 0), 1);
    }

    @Test
    void theResonanceEmphasizesTheCornerFrequency() {
        final var flat = gain(1000, 1000, 0);
        final var some = gain(1000, 1000, 0.4);
        final var much = gain(1000, 1000, 0.7);
        assertTrue(flat + 6 < some && some + 6 < much, flat + " " + some + " " + much);
    }

    @Test
    void itOscillatesAtTheCornerFrequency() {
        for (final var frequency : new double[] {100, 1000, 5000}) {
            final var filter = new LadderFilter(RATE);
            filter.next(0.01, frequency, 1);
            final var signal = Signal.record(RATE, 3, () -> filter.next(0, frequency, 1)).part(2, 3);
            assertEquals(frequency, signal.strongestFrequency(), frequency * 0.01);
            assertTrue(signal.peak() > 0.15 && signal.peak() < 0.6, "peak " + signal.peak());
        }
    }

    @Test
    void belowTheLimitItFallsSilent() {
        final var filter = new LadderFilter(RATE);
        filter.next(1, 500, LadderFilter.OSCILLATION - 0.05);
        final var signal = Signal.record(RATE, 2, () -> filter.next(0, 500, LadderFilter.OSCILLATION - 0.05));
        assertTrue(signal.part(1.5, 2).peak() < 1e-6);
    }

    /// Jumping controls and far too loud signals must not make it explode.
    @Test
    void itStaysStable() {
        final var filter = new LadderFilter(RATE);
        final var noise = new Noise(RATE, 7);
        final var signal = Signal.record(RATE, 3, () -> filter.next(noise.random() * 20,
                Math.pow(10, 2.5 + 3 * noise.random()), noise.random() * 2));
        assertTrue(signal.peak() < 2, "peak " + signal.peak());
    }

    /// Returns how much a quiet sine is amplified, in decibels.
    private static double gain(final double frequency, final double corner, final double resonance) {
        final var filter = new LadderFilter(RATE);
        final var index = new int[1];
        final var signal = Signal.record(RATE, 1, () ->
                filter.next(0.001 * Math.sin(2 * Math.PI * frequency * index[0]++ / RATE), corner, resonance));
        return Signal.decibels(signal.part(0.5, 1).amplitude(frequency) / 0.001);
    }
}
