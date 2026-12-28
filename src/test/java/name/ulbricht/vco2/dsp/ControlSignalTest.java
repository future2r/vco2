package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Tests the small blocks that shape control signals.
class ControlSignalTest {

    private static final double RATE = 96_000;

    @Test
    void theClockIsHighForHalfOfItsPeriod() {
        final var clock = new Clock(RATE);
        final var signal = Signal.record(RATE, 2, () -> clock.next(10) ? 1 : 0);
        var beats = 0;
        for (var index = 1; index < signal.samples().length; index++) {
            if (signal.samples()[index] > signal.samples()[index - 1]) {
                beats++;
            }
        }
        assertEquals(20, beats, 1);
        assertEquals(0.5, signal.mean(), 0.01);
    }

    @Test
    void sampleAndHoldOnlyLooksAtTheRisingClock() {
        final var held = new SampleAndHold();
        assertEquals(0, held.next(5, false));
        assertEquals(3, held.next(3, true));
        assertEquals(3, held.next(4, true));
        assertEquals(3, held.next(6, false));
        assertEquals(7, held.next(7, true));
    }

    @Test
    void theLagCoversTwoThirdsInItsTime() {
        final var lag = new Lag(RATE);
        Signal.record(RATE, 0.2, () -> lag.next(1, 0.2));
        assertEquals(1 - 1 / Math.E, lag.next(1, 0.2), 0.001);
        assertEquals(5, lag.next(5, 0));
        lag.reset(2);
        assertEquals(2, lag.next(2, 1));
    }

    @Test
    void theFollowerMeasuresThePeak() {
        final var follower = new EnvelopeFollower(RATE);
        final var oscillator = new Oscillator(RATE);
        final var signal = Signal.record(RATE, 1, () -> {
            oscillator.next(440, 0.5);
            return follower.next(3 * oscillator.sine());
        });
        assertEquals(3, signal.part(0.5, 1).mean(), 0.4);
        Signal.record(RATE, 1, () -> follower.next(0));
        assertEquals(0, follower.next(0), 1e-6);
    }

    @Test
    void theBlockerRemovesOnlyTheConstantPart() {
        final var blocker = new DcBlocker(RATE);
        final var oscillator = new Oscillator(RATE);
        final var signal = Signal.record(RATE, 2, () -> {
            oscillator.next(100, 0.5);
            return blocker.next(4 + oscillator.sine());
        }).part(1, 2);
        assertEquals(0, signal.mean(), 0.001);
        assertEquals(1, signal.peak(), 0.01);
    }

    /// Denormal numbers would slow the processor down.
    @Test
    void whatFadesAwayBecomesSilent() {
        final var rate = 1000.0;
        final var filter = new LadderFilter(rate);
        final var reverb = new SpringReverb(rate);
        final var blocker = new DcBlocker(rate);
        final var lag = new Lag(rate);
        final var follower = new EnvelopeFollower(rate);
        final var envelope = new Envelope(rate);
        envelope.next(true, false);
        for (var index = 0; index < 600 * rate; index++) {
            final var input = index == 0 ? 1 : 0;
            for (final var value : new double[] {filter.next(input, 5, 0), reverb.next(input), blocker.next(input),
                    lag.next(input, 0.1), follower.next(input), envelope.next(false, false)}) {
                assertTrue(value == 0 || Math.abs(value) > 1e-60, "denormal " + value);
            }
        }
    }

    @Test
    void theDelayLineReadsBetweenSamples() {
        final var line = new DelayLine(4);
        for (var sample = 0; sample < 20; sample++) {
            line.write(sample);
        }
        assertEquals(19, line.read(0));
        assertEquals(15, line.read(4));
        assertEquals(16.5, line.read(2.5));
    }

    @Test
    void saturationKeepsSmallValuesAndLimitsLargeOnes() {
        assertEquals(0.1, Saturation.limit(0.1), 0.001);
        assertEquals(1, Saturation.limit(100));
        assertEquals(-1, Saturation.limit(-100));
        var last = -1.0;
        for (var value = -4.0; value < 4; value += 0.01) {
            assertTrue(Saturation.limit(value) >= last);
            last = Saturation.limit(value);
        }
    }
}
