package name.ulbricht.vco2.library;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import name.ulbricht.vco2.engine.Player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundTest {

    private static final int A3 = 57;

    /// The sounds are about equally loud and never clip. What counts is the loudest half second: some fade away.
    @ParameterizedTest
    @EnumSource
    void isHeard(final Sound sound) {
        final var player = new Player(sound.load());
        player.engine().press(A3);
        final var signal = player.play(6);
        final var loudest = IntStream.range(0, 12).mapToDouble(part -> signal.part(part / 2.0, (part + 1) / 2.0).rms())
                .max().orElseThrow();
        final var info = sound + ": effective " + loudest + ", peak " + signal.peak();
        assertTrue(loudest > 0.05 && loudest < 0.3, info);
        assertTrue(signal.peak() < 0.95, info);
    }

    @ParameterizedTest
    @EnumSource
    void hasTexts(final Sound sound) {
        assertFalse(sound.title().isBlank());
        assertFalse(sound.description().isBlank());
        assertFalse(sound.source().isBlank());
    }

    /// Melodies are played on the keys: the sounds have to be in tune.
    @ParameterizedTest
    @EnumSource(names = {"OXYGENE_LEAD", "SINGING_LEAD"})
    void theLeadsAreInTune(final Sound sound) {
        final var player = new Player(sound.load());
        player.engine().press(A3);
        player.play(1);
        assertEquals(220, player.play(1).strongestFrequency(), 3);
    }

    /// Apart from those that play by themselves.
    @ParameterizedTest
    @EnumSource(mode = EnumSource.Mode.EXCLUDE,
            names = {"SPACE_SIGNALS", "EQUINOXE_RAIN", "SIREN", "STAIRCASE", "HELICOPTER"})
    void fallsSilentWithoutAKey(final Sound sound) {
        final var player = new Player(sound.load());
        player.engine().press(A3);
        player.play(1);
        player.engine().release(A3);
        player.play(9);
        assertTrue(player.play(0.2).peak() < 0.003);
    }

    @ParameterizedTest
    @EnumSource(names = {"SPACE_SIGNALS", "EQUINOXE_RAIN", "SIREN", "STAIRCASE", "HELICOPTER"})
    void playsByItself(final Sound sound) {
        assertTrue(new Player(sound.load()).play(4).rms() > 0.02);
    }

    @Test
    void theSoundsWithCablesHaveSome() {
        for (final var sound : Sound.values()) {
            assertTrue(sound.group() != Sound.Group.PATCHED || !sound.load().cables().isEmpty(), sound.toString());
        }
    }

    /// The library shows the groups one after the other; stepping through the sounds has to keep to that order.
    @Test
    void theSoundsOfAGroupFollowEachOther() {
        final var groups = Arrays.stream(Sound.values()).map(Sound::group).toList();
        assertEquals(groups.stream().sorted().toList(), groups);
    }
}
