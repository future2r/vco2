package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Checks that the fast ways to compute something give the same results as the usual ones.
class FastMathTest {

    @Test
    void wrappingIsTheRemainder() {
        for (var position = 0.0; position < 5; position += 0.0371) {
            assertEquals(position % 1, Phase.wrap(position));
        }
        assertEquals(0, Phase.wrap(1));
    }

    @Test
    void powersFollowEveryChangeOfTheExponent() {
        final var power = new PowerOfTwo();
        for (final var exponent : new double[] {0, 3, 3, -2, 0.5, 0}) {
            assertEquals(Math.pow(2, exponent), power.of(exponent), 1e-12);
        }
    }

    @Test
    void clippingKeepsTheRange() {
        assertEquals(-1, Saturation.clip(-1.5, -1, 2));
        assertEquals(0.5, Saturation.clip(0.5, -1, 2));
        assertEquals(2, Saturation.clip(7, -1, 2));
    }
}
