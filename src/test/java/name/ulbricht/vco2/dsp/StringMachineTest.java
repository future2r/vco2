package name.ulbricht.vco2.dsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Checks which keys of the string machine sound.
class StringMachineTest {

    private static final int SAMPLE_RATE = 48_000;

    private final StringMachine strings = new StringMachine(SAMPLE_RATE);

    StringMachineTest() {
        this.strings.setTimes(0.01, 0.05);
    }

    @Test
    void aKeySoundsAgainAfterItHasFadedAway() {
        this.strings.press(60);
        assertTrue(peak() > 0.01);
        this.strings.release(60);
        peak();
        assertEquals(0, peak(), 1e-6);
        this.strings.press(60);
        assertTrue(peak() > 0.01);
    }

    @Test
    void aKeyPressedAgainWhileItFadesSoundsOnce() {
        this.strings.press(60);
        final var once = peak();
        this.strings.release(60);
        this.strings.next(1, 1, 1);
        this.strings.press(60);
        assertEquals(once, peak(), once / 10);
    }

    @Test
    void aHeldKeyBeginsAgainAfterSilence() {
        this.strings.press(60);
        peak();
        this.strings.silence();
        assertTrue(peak() > 0.01);
    }

    /// Plays half a second and returns the highest level in its second half.
    private double peak() {
        var peak = 0.0;
        for (var index = 0; index < SAMPLE_RATE / 2; index++) {
            final var level = Math.abs(this.strings.next(1, 1, 1));
            peak = index < SAMPLE_RATE / 4 ? 0 : Math.max(peak, level);
        }
        return peak;
    }
}
