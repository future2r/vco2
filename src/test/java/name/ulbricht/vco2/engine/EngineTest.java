package name.ulbricht.vco2.engine;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Random;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;
import name.ulbricht.vco2.patch.Scale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Listens to the whole instrument.
class EngineTest {

    private static final int A4 = 69;

    /// The sawtooth of VCO 3 through the open filter, at once and steadily loud while a key is held.
    private static final Patch SAWTOOTH = Patch.INITIAL.with(Control.VCF_VCO3, 1).with(Control.VCF_FREQUENCY, 1)
            .with(Control.VCF_RESONANCE, 0).with(Control.ADSR_ATTACK, 0).with(Control.ADSR_SUSTAIN, 1)
            .with(Control.ADSR_RELEASE, 0).with(Control.REVERB_LEFT, 0).with(Control.REVERB_RIGHT, 0);

    @Test
    void withoutAKeyThereIsSilence() {
        assertTrue(new Player(SAWTOOTH).play(1).peak() < 1e-6);
    }

    @Test
    void theKeysPlayInTune() {
        for (final var key : new int[] {36, 48, 57, A4, 84}) {
            final var expected = 440 * Math.pow(2, (key - A4) / 12.0);
            // less than 2 cents wrong
            assertEquals(expected, press(SAWTOOTH, key).play(1.4).strongestFrequency(), expected * 0.001);
        }
    }

    @Test
    void aReleasedKeyFallsSilent() {
        final var player = press(SAWTOOTH, A4);
        final var level = player.play(0.5).part(0.2, 0.5).rms();
        assertTrue(level > 0.1 && level < 0.5, "level " + level);
        player.engine().release(0, A4);
        assertTrue(player.play(0.5).part(0.2, 0.5).peak() < 1e-4);
    }

    @Test
    void theLastKeyCountsAndTheOneBeforeComesBack() {
        final var player = press(SAWTOOTH, 60);
        player.engine().press(0, A4);
        assertEquals(440, player.play(1.4).strongestFrequency(), 1);
        player.engine().release(0, A4);
        assertEquals(261.6, player.play(1.4).strongestFrequency(), 1);
    }

    /// A tap that is shorter than a block must still be heard.
    @Test
    void theShortestTapSounds() {
        final var player = press(SAWTOOTH, A4);
        player.engine().release(0, A4);
        final var signal = player.play(0.5);
        assertTrue(signal.part(0, 0.05).peak() > 0.05);
        assertTrue(signal.part(0.3, 0.5).peak() < 1e-4);
    }

    @Test
    void theEnvelopeShapesTheVolume() {
        final var patch = SAWTOOTH.with(Control.ADSR_ATTACK, Scale.ATTACK_TIME.toPosition(0.5));
        final var signal = press(patch, A4).play(1);
        final var early = signal.part(0.1, 0.15).rms();
        final var later = signal.part(0.3, 0.35).rms();
        final var full = signal.part(0.6, 0.65).rms();
        assertTrue(early * 2 < later && later * 1.5 < full, early + " " + later + " " + full);
    }

    @Test
    void portamentoGlides() {
        final var player = press(SAWTOOTH.with(Control.KEYBOARD_PORTAMENTO, Scale.LAG_TIME.toPosition(0.3)), 45);
        player.play(3);
        player.engine().press(0, A4);
        final var glide = player.play(4);
        final var middle = glide.part(0.1, 0.35).strongestFrequency();
        assertTrue(middle > 120 && middle < 420, "glides through " + middle);
        assertEquals(440, glide.part(2.6, 4).strongestFrequency(), 1);
    }

    @Test
    void theFilterTakesTheHighFrequencies() {
        final var open = press(SAWTOOTH, A4).play(1.4);
        // the keyboard moves the filter, too: 2.75 octaves for this key
        final var closed = press(SAWTOOTH.with(Control.VCF_FREQUENCY, Scale.FREQUENCY.toPosition(65.4)), A4).play(1.4);
        assertEquals(-20, Signal.decibels(open.amplitude(4400) / open.amplitude(440)), 2);
        assertTrue(Signal.decibels(closed.amplitude(4400) / closed.amplitude(440)) < -80);
    }

    @Test
    void theRingModulatorGivesSumAndDifference() {
        final var patch = SAWTOOTH.with(Control.VCF_VCO3, 0).with(Control.VCF_RING, 1).with(Control.RING_VCO1, 1)
                .with(Control.RING_VCO2, 1).with(Control.VCO2_FREQUENCY, Scale.FREQUENCY.toPosition(150))
                .withCable(Jack.VCO3_PULSE, Jack.RING_IN_1);
        final var signal = press(patch, 48).play(1.4);
        final var first = 130.81;
        final var second = 300.0;
        assertTrue(signal.amplitude(second - first) > 0.03);
        assertTrue(signal.amplitude(second + first) > 0.03);
        assertTrue(signal.amplitude(second) < 0.003);
    }

    @Test
    void aCableReplacesTheInternalWire() {
        final var cable = SAWTOOTH.withCable(Jack.VCO2_SINE, Jack.VCF_IN_4);
        final var signal = press(cable, A4).play(1.4);
        assertEquals(440, signal.strongestFrequency(), 1);
        // -9.5 dB in a sawtooth; the soft limits of filter, amplifier and output leave a little
        assertTrue(Signal.decibels(signal.amplitude(1320) / signal.amplitude(440)) < -25);
    }

    @Test
    void inTheLowRangeTheKeyboardIsDisconnected() {
        // VCO 2 as a slow oscillator opens and closes the amplifier, for every key at the same speed
        final var patch = SAWTOOTH.with(Control.VCO2_LOW, 1)
                .with(Control.VCO2_FREQUENCY, Scale.FREQUENCY.toPosition(4 / 0.003))
                .with(Control.VCA_ADSR, 0).with(Control.VCA_AR, 1).withCable(Jack.VCO2_PULSE,
                        Jack.VCA_LINEAR_IN);
        for (final var key : new int[] {40, 80}) {
            final var signal = press(patch, key).play(4);
            var beats = 0;
            var loud = true;
            for (var time = 0.0; time < 3.99; time += 0.01) {
                final var now = signal.part(time, time + 0.01).rms() > 0.05;
                if (now && !loud) {
                    beats++;
                }
                loud = now;
            }
            assertEquals(16, beats, 1);
        }
    }

    /// Also a cable that replaces the internal wire by the same connection.
    @Test
    void inTheLowRangeAKeyboardCableStillWorks() {
        final var patch = SAWTOOTH.with(Control.VCO3_LOW, 1).with(Control.VCO3_FREQUENCY, 1);
        assertEquals(30, press(patch, 72).play(2).strongestFrequency(), 1);
        final var cable = patch.withCable(Jack.KEYBOARD_CV, Jack.VCO3_KEYBOARD_IN);
        assertEquals(240, press(cable, 72).play(2).strongestFrequency(), 1);
    }

    @Test
    void sampleAndHoldPlaysRandomSteps() {
        final var patch = SAWTOOTH.with(Control.NOISE_LEVEL, 1).with(Control.NOISE_COLOR, 1)
                .with(Control.HOLD_LEVEL, 1).with(Control.HOLD_RATE, Scale.CLOCK_RATE.toPosition(4))
                .withCable(Jack.HOLD, Jack.VCO3_KEYBOARD_IN).with(Control.VCO3_FREQUENCY, 0.6);
        final var player = press(patch, A4);
        final var frequencies = new TreeSet<Long>();
        for (var step = 0; step < 8; step++) {
            frequencies.add(Math.round(player.play(0.25).part(0.02, 0.2).strongestFrequency() / 20));
        }
        assertTrue(frequencies.size() >= 5, "only " + frequencies);
    }

    @Test
    void panAndReverberationWork() {
        final var left = press(SAWTOOTH.with(Control.MIXER_PAN, 0), A4).playStereo(0.5);
        assertTrue(left.left().rms() > 0.1 && left.right().peak() < 1e-3);

        final var player = press(SAWTOOTH.with(Control.REVERB_LEFT, 1), A4);
        player.play(0.5);
        player.engine().release(0, A4);
        final var echo = player.playStereo(1);
        assertTrue(echo.left().part(0.2, 0.5).rms() > 0.003);
        assertTrue(echo.right().part(0.2, 0.5).rms() < 1e-4);
    }

    @Test
    void theManualStartNeedsNoKey() {
        final var player = new Player(SAWTOOTH);
        player.engine().setManualStart(0, true);
        assertTrue(player.play(0.2).rms() > 0.1);
        player.engine().releaseAll(0);
        assertTrue(player.play(0.3).part(0.2, 0.3).peak() < 1e-4);
    }

    @Test
    void theSamePatchAlwaysSoundsTheSame() {
        final var patch = SAWTOOTH.with(Control.NOISE_LEVEL, 1).with(Control.VCF_NOISE, 1);
        assertArrayEquals(press(patch, A4).play(0.3).samples(), press(patch, A4).play(0.3).samples());
    }

    @Test
    void movingAControlDoesNotCrackle() {
        final var player = press(SAWTOOTH.withCable(Jack.VCO3_PULSE, Jack.MULTIPLE_IN).with(Control.VCF_VCO3, 0)
                .with(Control.VCF_VCO2, 1).withCable(Jack.VCO2_SINE, Jack.VCF_IN_3), 48);
        player.play(0.5);
        player.engine().move(0, Control.SPEAKER_LEFT, 0);
        final var fading = player.play(0.1);
        for (var index = 1; index < fading.samples().length; index++) {
            assertTrue(Math.abs(fading.samples()[index] - fading.samples()[index - 1]) < 0.02);
        }
    }

    /// Every combination has to stay playable, however wild: no silence for ever, no invalid numbers.
    @Test
    void anyPatchStaysWithinItsLimits() {
        final var random = new Random(1);
        final var outputs = Arrays.stream(Jack.values())
                .filter(jack -> !jack.isInput() && jack != Jack.TEN_VOLTS).toList();
        final var inputs = Arrays.stream(Jack.values()).filter(Jack::isInput).toList();
        for (var round = 0; round < 25; round++) {
            final var positions = new EnumMap<Control, Double>(Control.class);
            for (final var control : Patch.INITIAL.positions().keySet()) {
                positions.put(control, random.nextInt(4) == 0 ? (double) random.nextInt(2) : random.nextDouble());
            }
            final var cables = new EnumMap<Jack, Jack>(Jack.class);
            for (var cable = random.nextInt(30); cable > 0; cable--) {
                cables.put(inputs.get(random.nextInt(inputs.size())), outputs.get(random.nextInt(outputs.size())));
            }
            final var player = press(new Patch(positions, cables), 36 + random.nextInt(49));
            assertTrue(player.play(0.5).peak() <= 1, "round " + round);

            // a tame patch must sound again afterwards
            player.engine().load(Piece.of(SAWTOOTH));
            player.play(1.5);
            assertTrue(player.play(0.2).rms() > 0.1, "round " + round);
        }
    }

    @Test
    void theScopeShowsWhatWasPlayed() {
        final var player = press(SAWTOOTH.with(Control.MIXER_PAN, 0.5), A4);
        final var signal = player.play(0.5);
        final var shown = new float[1000];
        player.engine().scope().read(shown);
        for (var index = 0; index < shown.length; index++) {
            assertEquals(signal.samples()[signal.samples().length - shown.length + index], shown[index], 1e-6);
        }
    }

    /// Two devices with a key each, one on the left and one on the right.
    @Test
    void theDevicesPlayTogether() {
        final var player = new Player(Piece.of(SAWTOOTH.with(Control.DEVICE_PAN, 0))
                .with(1, new Device("", SAWTOOTH.with(Control.DEVICE_PAN, 1))));
        player.engine().press(0, A4);
        player.engine().press(1, A4 + 12);
        final var signal = player.playStereo(1.4);
        assertEquals(440, signal.left().strongestFrequency(), 1);
        assertEquals(880, signal.right().strongestFrequency(), 1);
        player.engine().releaseAll(0);
        final var second = player.playStereo(0.5);
        assertTrue(second.left().part(0.2, 0.5).peak() < 1e-4);
        assertTrue(second.right().part(0.2, 0.5).rms() > 0.1);
    }

    @Test
    void theLevelDoesNotChangeTheSoundAtItsInitialPosition() {
        final var quiet = press(SAWTOOTH.with(Control.DEVICE_LEVEL, 0.35), A4).play(0.5).rms();
        assertEquals(4, press(SAWTOOTH, A4).play(0.5).rms() / quiet, 0.05);
        assertTrue(press(SAWTOOTH.with(Control.DEVICE_LEVEL, 0), A4).play(0.5).peak() < 1e-6);
    }

    /// Also the echo of what was played before must not come back.
    @Test
    void aDeviceIsSwitchedOffAndOn() {
        final var player = press(SAWTOOTH.with(Control.ECHO_ON, 1).with(Control.ECHO_MIX, 1)
                .with(Control.ECHO_REPEAT, 0.8).with(Control.REVERB_LEFT, 1), A4);
        assertTrue(player.play(1).rms() > 0.1);
        player.engine().move(0, Control.DEVICE_ON, 0);
        final var end = player.play(0.5);
        for (var index = 1; index < end.samples().length; index++) {
            assertTrue(Math.abs(end.samples()[index] - end.samples()[index - 1]) < 0.7);
        }
        assertEquals(0, end.part(0.2, 0.5).peak());
        player.engine().release(0, A4);
        player.engine().move(0, Control.DEVICE_ON, 1);
        assertTrue(player.play(1).part(0.1, 1).peak() < 1e-3);
        player.engine().press(0, A4);
        assertTrue(player.play(0.5).rms() > 0.1);
    }

    private static Player press(final Patch patch, final int key) {
        final var player = new Player(patch);
        player.engine().press(0, key);
        return player;
    }
}
