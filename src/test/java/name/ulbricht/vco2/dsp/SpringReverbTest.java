package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringReverbTest {

    private static final double RATE = 96_000;

    @Test
    void theReverberationFadesAway() {
        final var reverb = new SpringReverb(RATE);
        final var noise = new Noise(RATE, 1);
        final var count = new int[1];
        final var signal = Signal.record(RATE, 6, () -> reverb.next(count[0]++ < 0.1 * RATE ? noise.random() : 0));

        assertEquals(0, signal.part(0, 0.029).peak());
        final var early = signal.part(0.2, 0.5).rms();
        final var late = signal.part(1.2, 1.5).rms();
        assertTrue(early > 0.02, "early " + early);
        final var fall = Signal.decibels(late / early);
        assertTrue(fall < -18 && fall > -35, "fall per second " + fall);
        assertTrue(signal.part(5.5, 6).peak() < 1e-4);
    }

    @Test
    void aLoudToneDoesNotBuildUp() {
        final var reverb = new SpringReverb(RATE);
        final var oscillator = new Oscillator(RATE);
        final var signal = Signal.record(RATE, 8, () -> {
            oscillator.next(110, 0.5);
            return reverb.next(oscillator.sawtooth());
        });
        assertTrue(signal.peak() < 6, "peak " + signal.peak());
    }
}
