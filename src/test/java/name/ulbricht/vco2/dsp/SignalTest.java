package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Checks the measurements themselves with signals whose values are known.
class SignalTest {

    private static final double RATE = 48_000;

    @Test
    void measuresASine() {
        final var signal = sine(1234.5, 0.5);
        assertEquals(0.5, signal.peak(), 0.001);
        assertEquals(0.5 / Math.sqrt(2), signal.rms(), 0.001);
        assertEquals(0, signal.mean(), 0.001);
        assertEquals(0.5, signal.amplitude(1234.5), 0.001);
        assertEquals(0, signal.amplitude(2000), 0.0001);
        assertEquals(1234.5, signal.strongestFrequency(), 0.05);
    }

    @Test
    void findsInharmonicParts() {
        final var pure = sine(1000, 1);
        final var other = sine(1500, 0.01);
        final var index = new int[1];
        final var mixed = Signal.record(RATE, 1, () -> pure.samples()[index[0]] + other.samples()[index[0]++]);
        assertEquals(-40, mixed.inharmonicPart(1000, 20_000), 0.5);
    }

    private static Signal sine(final double frequency, final double amplitude) {
        final var index = new int[1];
        return Signal.record(RATE, 1, () -> amplitude * Math.sin(2 * Math.PI * frequency * index[0]++ / RATE));
    }
}
