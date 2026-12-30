package name.ulbricht.vco2.engine;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;
import name.ulbricht.vco2.patch.Scale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The sequencer, the rhythm and the strings, as they are heard.
class SequencerTest {

    /// The seconds of a step at 150 beats per minute.
    private static final double STEP = 0.1;

    /// A plain sawtooth, and a sequence of two tones an octave apart.
    private static final Piece SEQUENCE = sequence();

    private static Piece sequence() {
        var piece = Piece.of(Patch.INITIAL).with(Control.VCF_VCO3, 1).with(Control.VCF_FREQUENCY, 1)
                .with(Control.VCF_RESONANCE, 0).with(Control.VCA_ADSR, 0).with(Control.VCA_AR, 1)
                .with(Control.AR_ATTACK, 0).with(Control.AR_RELEASE, 0)
                .with(Control.REVERB_LEFT, 0).with(Control.REVERB_RIGHT, 0)
                .with(Control.TEMPO, Scale.TEMPO.toPosition(150)).with(Control.DEVICE_SEQUENCED, 1);
        for (var step = 0; step < Engine.STEPS; step++) {
            piece = piece.with(Control.step(step), Scale.STEP.toPosition(step % 2 == 0 ? 9 : 21))
                    .with(Control.gate(step), step == 5 ? 0 : 1);
        }
        return piece;
    }

    @Test
    void theStepsPlayInTime() {
        final var player = new Player(SEQUENCE);
        assertEquals(-1, player.engine().step());
        player.engine().setRunning(true);
        // a whole bar and the first step of the next one
        final var signal = player.play(17 * STEP);
        for (var step = 0; step < 17; step++) {
            // two thirds of a step sound
            final var sounding = step(signal, step, 0.1, 0.6);
            if (step == 5) {
                assertTrue(sounding.peak() < 0.01);
            } else {
                assertEquals(step % 2 == 0 ? 110 : 220, sounding.strongestFrequency(), 6, "step " + step);
            }
            assertTrue(step(signal, step, 0.85, 0.95).peak() < 0.01, "end of step " + step);
        }
        assertEquals(1, player.engine().step(), 1);
    }

    private static Signal step(final Signal signal, final int step, final double from, final double to) {
        return signal.part((step + from) * STEP, (step + to) * STEP);
    }

    @Test
    void theSequencerTakesThePlaceOfTheKeyboard() {
        final var player = new Player(SEQUENCE);
        player.engine().setRunning(true);
        player.engine().press(0, 81);
        assertEquals(110, step(player.play(STEP), 0, 0.1, 0.6).strongestFrequency(), 6);
        player.engine().setRunning(false);
        // the held key sounds again
        assertEquals(880, player.play(1).strongestFrequency(), 3);
        assertEquals(-1, player.engine().step());
        player.engine().releaseAll(0);
        assertTrue(player.play(0.5).part(0.2, 0.5).peak() < 1e-3);
    }

    @Test
    void theLastToneKeepsItsPitchAfterTheEnd() {
        final var player = new Player(SEQUENCE.with(Control.AR_RELEASE, Scale.FALL_TIME.toPosition(3)));
        player.engine().setRunning(true);
        player.play(STEP / 2);
        player.engine().setRunning(false);
        assertEquals(110, player.play(0.3).strongestFrequency(), 3);
    }

    @Test
    void aDeviceThatIsSwitchedOnWaitsForTheNextStep() {
        final var player = new Player(SEQUENCE.with(Control.TEMPO, Scale.TEMPO.toPosition(60)));
        final var step = 0.25;
        player.engine().setRunning(true);
        player.play(0.02);
        player.engine().move(0, Control.DEVICE_ON, 0);
        // until the pause between two tones
        player.play(2.7 * step - 0.02);
        player.engine().move(0, Control.DEVICE_ON, 1);
        assertTrue(player.play(0.2 * step).peak() < 1e-3);
        assertTrue(player.play(step).peak() > 0.05);
    }

    @Test
    void theRhythmBeatsInTime() {
        final var piece = Piece.of(Patch.INITIAL).with(Control.RHYTHM_ROCK, 1).with(Control.RHYTHM_SLOW_ROCK, 0)
                .with(Control.RHYTHM_LEVEL, 1).with(Control.RHYTHM_ON, 1)
                .with(Control.TEMPO, Scale.TEMPO.toPosition(150));
        final var player = new Player(piece);
        assertTrue(player.play(0.5).peak() < 1e-6);
        player.engine().setRunning(true);
        final var signal = player.play(16 * STEP);
        // a hit on every eighth, nothing new between them
        for (var step = 0; step < 16; step += 2) {
            final var hit = step(signal, step, 0, 0.3).power(3000, 20_000);
            final var between = step(signal, step + 1, 0.2, 0.8).power(3000, 20_000);
            assertTrue(hit > 20 * between, "step " + step + ": " + hit + " " + between);
        }
        // the bass drum on the first beat, not on the second
        assertTrue(step(signal, 0, 0, 1).power(40, 120) > 5 * step(signal, 4, 0, 1).power(40, 120));
    }

    /// A device that is not sequenced plays its keys meanwhile, in time with the others.
    @Test
    void onlySequencedDevicesFollowTheSequencer() {
        final var keys = SEQUENCE.device(0).patch().with(Control.DEVICE_SEQUENCED, 0).with(Control.DEVICE_PAN, 1);
        final var player = new Player(SEQUENCE.with(Control.DEVICE_PAN, 0).with(1, new Device("", keys)));
        player.engine().press(1, 81);
        player.engine().setRunning(true);
        final var signal = player.playStereo(4 * STEP);
        assertEquals(110, step(signal.left(), 0, 0.1, 0.6).strongestFrequency(), 6);
        assertEquals(220, step(signal.left(), 1, 0.1, 0.6).strongestFrequency(), 6);
        assertEquals(880, signal.right().strongestFrequency(), 6);
    }

    @Test
    void theStringsPlayChordsBesideTheSequence() {
        final var player = new Player(Patch.INITIAL.with(Control.DEVICE_SEQUENCED, 1).with(Control.STRINGS_ON, 1)
                .with(Control.MIXER_VCA, 0).with(Control.STRINGS_ENSEMBLE, 0));
        player.engine().setRunning(true);
        player.engine().press(0, 57);
        player.engine().press(0, 64);
        player.play(0.5);
        final var signal = player.play(1.4);
        assertTrue(signal.amplitude(220) > 0.03 && signal.amplitude(329.63) > 0.03);
        player.engine().releaseAll(0);
        player.play(3);
        assertTrue(player.play(0.2).peak() < 1e-3);
    }
}
