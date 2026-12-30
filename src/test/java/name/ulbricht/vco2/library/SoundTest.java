package name.ulbricht.vco2.library;

import java.util.Arrays;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.engine.Player;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Piece;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class SoundTest {

    private static final int A3 = 57;

    /// The sounds are about equally loud and never clip. What counts is the loudest half second: some fade away.
    @ParameterizedTest
    @EnumSource
    void isHeard(final Sound sound) {
        final var player = new Player(sound.piece());
        player.engine().press(0, A3);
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

    /// An explanation is about what the sound sets, not about what is always there.
    @ParameterizedTest
    @EnumSource
    void theExplanationFitsTheSound(final Sound sound) {
        final var piece = sound.piece();
        assertFalse(sound.points().isEmpty());
        for (final var point : sound.points()) {
            assertFalse(point.title().isBlank());
            assertFalse(point.explanation().isBlank());
            assertNotEquals(Marks.NONE, point.marks());
            final var number = point.marks().device();
            assertTrue(piece.device(number).isOn());
            for (final var control : point.marks().controls()) {
                assertNotEquals(control.initial(), piece.get(number, control), point.title() + ": " + control);
            }
            final var cables = piece.device(number).patch().cables();
            for (final var jack : point.marks().jacks()) {
                assertTrue(cables.containsKey(jack) || cables.containsValue(jack),
                        point.title() + ": " + jack);
            }
        }
    }

    /// Without what a point of the explanation is about, the sound is a different one.
    @ParameterizedTest
    @EnumSource
    void theExplainedSettingsAreHeard(final Sound sound) {
        final var piece = sound.piece();
        for (final var point : sound.points()) {
            final var alone = alone(piece, point.marks().device());
            final var original = playTwoKeys(sound, alone);
            final var changed = playTwoKeys(sound, without(alone, point.marks()));
            final var difference = IntStream.range(0, original.samples().length)
                    .mapToDouble(index -> original.samples()[index] - changed.samples()[index]).toArray();
            final var ratio = new Signal(original.sampleRate(), difference).rms() / original.rms();
            assertTrue(ratio > 0.05, sound + ", " + point.title() + ": " + ratio);
        }
    }

    private static Signal playTwoKeys(final Sound sound, final Piece piece) {
        final var player = sound.play() == Sound.Play.SEQUENCER ? Player.start(piece) : new Player(piece);
        player.engine().press(0, A3);
        player.play(0.5);
        player.engine().release(0, A3);
        player.engine().press(0, A3 + 7);
        return player.play(1.5);
    }

    /// Returns a piece without the rhythm in which only one device plays.
    private static Piece alone(final Piece piece, final int number) {
        var alone = piece.with(Control.RHYTHM_ON, 0);
        for (var other = 0; other < Piece.DEVICES; other++) {
            alone = other == number ? alone : alone.with(other, Control.DEVICE_ON, 0);
        }
        return alone;
    }

    private static Piece without(final Piece piece, final Marks marks) {
        var changed = piece;
        for (final var control : marks.controls()) {
            changed = changed.with(marks.device(), control, control.initial());
        }
        var patch = changed.device(marks.device()).patch();
        for (final var cable : patch.cables().entrySet()) {
            if (marks.jacks().contains(cable.getKey()) || marks.jacks().contains(cable.getValue())) {
                patch = patch.withoutCable(cable.getKey());
            }
        }
        return changed.with(marks.device(), changed.device(marks.device()).withPatch(patch));
    }

    /// Melodies are played on the keys: the sounds have to be in tune. The springs of the reverb would add a pitch of
    /// their own.
    @ParameterizedTest
    @EnumSource(names = {"OXYGENE_LEAD", "SINGING_LEAD", "MAGIC_FLY", "SUPERNATURE"})
    void theLeadsAreInTune(final Sound sound) {
        final var player = new Player(sound.patch().with(Control.REVERB_LEFT, 0).with(Control.REVERB_RIGHT, 0));
        player.engine().press(0, A3);
        player.play(1);
        assertEquals(220, player.play(1).strongestFrequency(), 3);
    }

    /// Apart from those that play by themselves.
    @ParameterizedTest
    @EnumSource
    void fallsSilentWithoutAKey(final Sound sound) {
        assumeFalse(sound.play() == Sound.Play.ITSELF);
        final var player = new Player(alone(sound.piece(), 0));
        player.engine().press(0, A3);
        player.play(1);
        player.engine().release(0, A3);
        player.play(9);
        assertTrue(player.play(0.2).peak() < 0.003);
    }

    @ParameterizedTest
    @EnumSource
    void playsByItself(final Sound sound) {
        assumeTrue(sound.play() == Sound.Play.ITSELF);
        assertTrue(new Player(sound.piece()).play(4).rms() > 0.02);
    }

    @ParameterizedTest
    @EnumSource
    void theSequencerPlays(final Sound sound) {
        assumeTrue(sound.play() == Sound.Play.SEQUENCER);
        final var player = Player.start(sound.piece());
        final var signal = player.play(8);
        assertTrue(signal.rms() > 0.05, sound + ": effective " + signal.rms());
        assertTrue(signal.peak() < 0.95, sound + ": peak " + signal.peak());
    }

    /// Only what the sequencer plays may need several devices; anything else can join any piece.
    @ParameterizedTest
    @EnumSource
    void aPieceHasASequence(final Sound sound) {
        assertEquals(sound.play() == Sound.Play.SEQUENCER ? 1 : 0, sound.patch().get(Control.DEVICE_SEQUENCED));
        final var devices = sound.piece().devices();
        final var playing = devices.stream().filter(Device::isOn).toList();
        assertEquals(playing.size() == 1, playing.getFirst().name().equals(sound.title()));
        assertEquals(playing.size(), playing.stream().map(Device::name).distinct().count());
        assertFalse(Sound.spare().isOn());
        devices.stream().filter(device -> !device.isOn()).forEach(device -> assertEquals(Sound.spare(), device));
        assertEquals(sound.isPiece(), playing.size() > 1);
        // every device that plays is explained
        assertEquals(playing.size(), sound.points().stream().map(point -> point.marks().device()).distinct().count());
    }

    @Test
    void theSoundsWithCablesHaveSome() {
        for (final var sound : Sound.values()) {
            assertTrue(sound.group() != Sound.Group.PATCHED || !sound.patch().cables().isEmpty(), sound.toString());
        }
    }

    /// The library shows the groups one after the other; stepping through the sounds has to keep to that order.
    @Test
    void theSoundsOfAGroupFollowEachOther() {
        final var groups = Arrays.stream(Sound.values()).map(Sound::group).toList();
        assertEquals(groups.stream().sorted().toList(), groups);
    }
}
