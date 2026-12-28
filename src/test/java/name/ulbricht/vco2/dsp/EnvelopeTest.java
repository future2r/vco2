package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvelopeTest {

    private static final double RATE = 96_000;

    @Test
    void theTimesAreKept() {
        final var envelope = new Envelope(RATE);
        envelope.setTimes(0.1, 0.4, 0.2);
        envelope.setSustain(0.5);

        assertEquals(0.1, secondsUntil(envelope, true, 1), 0.001);
        advance(envelope, true, 0.4);
        assertEquals(0.505, envelope.next(true, false), 0.001);
        advance(envelope, true, 2);
        assertEquals(0.5, envelope.next(true, false), 0.0001);
        advance(envelope, false, 0.2);
        assertEquals(0.005, envelope.next(false, false), 0.0005);
    }

    @Test
    void withoutTimeItIsStillNoStep() {
        final var envelope = new Envelope(RATE);
        assertTrue(envelope.next(true, false) < 1);
        assertTrue(secondsUntil(envelope, true, 1) < 0.001);
    }

    @Test
    void aTriggerStartsTheAttackAgainFromTheCurrentLevel() {
        final var envelope = new Envelope(RATE);
        envelope.setTimes(0.05, 0.05, 0.05);
        envelope.setSustain(0.3);
        advance(envelope, true, 1);

        final var level = envelope.next(true, true);

        assertEquals(0.3, level, 0.01);
        assertTrue(secondsUntil(envelope, true, 1) < 0.05);
    }

    @Test
    void theReleaseInterruptsTheAttack() {
        final var envelope = new Envelope(RATE);
        envelope.setTimes(1, 0.1, 0.1);
        advance(envelope, true, 0.3);
        final var level = envelope.next(true, false);
        assertTrue(envelope.next(false, false) < level);
        advance(envelope, false, 1);
        assertEquals(0, envelope.next(false, false), 1e-6);
    }

    private static void advance(final Envelope envelope, final boolean gate, final double seconds) {
        for (var index = 0; index < seconds * RATE; index++) {
            envelope.next(gate, false);
        }
    }

    private static double secondsUntil(final Envelope envelope, final boolean gate, final double level) {
        var count = 1;
        while (envelope.next(gate, false) < level && count < RATE * 10) {
            count++;
        }
        return count / RATE;
    }
}
