package name.ulbricht.vco2.library;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import name.ulbricht.vco2.engine.Player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundTest {

    private static final int A3 = 57;

    /// The sounds are about equally loud and never clip.
    @ParameterizedTest
    @EnumSource
    void isHeard(final Sound sound) {
        final var player = new Player(sound.load());
        player.engine().press(A3);
        final var signal = player.play(6);
        final var info = sound + ": effective " + signal.rms() + ", peak " + signal.peak();
        assertTrue(signal.rms() > 0.02 && signal.rms() < 0.3, info);
        assertTrue(signal.peak() < 0.95, info);
    }

    @ParameterizedTest
    @EnumSource
    void hasTexts(final Sound sound) {
        assertFalse(sound.title().isBlank());
        assertFalse(sound.description().isBlank());
        assertFalse(sound.source().isBlank());
    }

    /// The melody is played on the keys: the sound has to be in tune.
    @Test
    void theLeadIsInTune() {
        final var player = new Player(Sound.OXYGENE_LEAD.load());
        player.engine().press(A3);
        player.play(1);
        assertEquals(220, player.play(1).strongestFrequency(), 3);
    }

    /// Apart from the one that plays by itself.
    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE, names = "SPACE_SIGNALS")
    void fallsSilentWithoutAKey(final Sound sound) {
        final var player = new Player(sound.load());
        player.engine().press(A3);
        player.play(1);
        player.engine().release(A3);
        player.play(9);
        assertTrue(player.play(0.2).peak() < 0.003);
    }

    @Test
    void theSignalsFromSpacePlayByThemselves() {
        assertTrue(new Player(Sound.SPACE_SIGNALS.load()).play(4).rms() > 0.02);
    }
}
