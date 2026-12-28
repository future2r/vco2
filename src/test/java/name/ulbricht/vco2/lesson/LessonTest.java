package name.ulbricht.vco2.lesson;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.engine.Player;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Follows the lessons and measures whether what they promise is heard.
class LessonTest {

    private static final int A3 = 57;

    @Test
    void theStepsFollowEachOther() {
        final var steps = new ArrayList<LessonStep>();
        var next = Optional.of(Lesson.values()[0].first());
        while (next.isPresent()) {
            final var step = next.get();
            assertEquals(Optional.ofNullable(steps.isEmpty() ? null : steps.getLast()), step.previous());
            steps.add(step);
            next = step.next();
        }
        assertEquals(List.of(Lesson.values()).stream().mapToInt(Lesson::size).sum(), steps.size());
        for (final var step : steps) {
            for (final var text : List.of(step.topic(), step.task(), step.result(), step.lesson().title())) {
                assertFalse(text.isBlank(), step.toString());
            }
            // only the last step leaves open what to do
            assertEquals(step.next().isEmpty(), step.controls().isEmpty() && step.jacks().isEmpty(), step.toString());
        }
    }

    /// Nobody wants to begin with silence.
    @Test
    void everyStepIsHeardAtItsStart() {
        for (final var lesson : Lesson.values()) {
            for (var index = 0; index < lesson.size(); index++) {
                final var rms = play(start(lesson, index)).rms();
                assertTrue(rms > 0.02 && rms < 0.4, lesson + " " + (index + 1) + ": " + rms);
            }
        }
    }

    @Test
    void theInputsOfThePathSilenceTheTone() {
        assertTrue(play(start(Lesson.SIGNAL_PATH, 0).with(Control.VCF_VCO3, 0)).rms() < 0.001);
        for (final var control : List.of(Control.VCA_VCF, Control.MIXER_VCA)) {
            assertTrue(play(start(Lesson.SIGNAL_PATH, 1).with(control, 0)).rms() < 0.001);
        }
        final var start = start(Lesson.SIGNAL_PATH, 2);
        assertTrue(new Player(start).play(1).rms() < 0.001);
        assertTrue(new Player(start.with(Control.VCA_GAIN, 0.3)).play(1).rms() > 0.02);
    }

    @Test
    void theOscillatorChangesPitchAndColor() {
        assertEquals(220, play(start(Lesson.OSCILLATOR, 0)).strongestFrequency(), 3);
        final var higher = Control.VCO3_FREQUENCY.initial() + 1 / Math.log(1000) * Math.log(2);
        assertEquals(440, play(start(Lesson.OSCILLATOR, 0).with(Control.VCO3_FREQUENCY, higher))
                .strongestFrequency(), 5);

        final var sawtooth = play(start(Lesson.OSCILLATOR, 1));
        final var square = play(start(Lesson.OSCILLATOR, 1).with(Control.VCF_VCO3, 0).with(Control.VCF_VCO1, 0.7));
        assertTrue(sawtooth.amplitude(440) > 5 * square.amplitude(440), "a square has no even harmonics");

        final var steady = start(Lesson.OSCILLATOR, 2);
        assertTrue(unevenness(steady.with(Control.VCO3_FINE, 0.53)) > unevenness(steady) + 0.1, "no beating");

        final var pulse = start(Lesson.OSCILLATOR, 3);
        assertTrue(play(pulse.with(Control.VCO2_WIDTH, 0.05)).amplitude(440) > 5 * play(pulse).amplitude(440));
    }

    @Test
    void theFilterChangesTheBrightness() {
        final var start = start(Lesson.FILTER, 0);
        final var dull = play(start.with(Control.VCF_FREQUENCY, 0.3));
        assertTrue(dull.amplitude(880) < play(start).amplitude(880) / 5, "the tone stays bright");
        // the keyboard moves the filter, too: its limit is at 440 Hz then
        final var resonant = start(Lesson.FILTER, 1).with(Control.VCF_FREQUENCY, 0.372);
        assertTrue(play(resonant).amplitude(440) > play(resonant.with(Control.VCF_RESONANCE, 0.1)).amplitude(440));

        // it sings between the overtones of the key
        final var singing = play(start(Lesson.FILTER, 1).with(Control.VCF_RESONANCE, 1)
                .with(Control.VCF_FREQUENCY, 0.55)).inharmonicPart(220, 5000);
        assertTrue(singing > -6, singing + " dB");

        final var moved = attack(start(Lesson.FILTER, 2).with(Control.VCF_FM_ADSR, 0.5));
        assertTrue(brightness(moved.part(0.05, 0.25)) > 3 * brightness(moved.part(1.3, 1.5)), "the tone stays bright");
    }

    @Test
    void theEnvelopesShapeTheVolume() {
        final var slow = attack(start(Lesson.ENVELOPE, 0).with(Control.AR_ATTACK, 0.8));
        assertTrue(slow.part(0, 0.1).rms() < slow.part(1.2, 1.4).rms() / 5, "the tone stays bright");
        final var plucked = attack(start(Lesson.ENVELOPE, 1).with(Control.ADSR_SUSTAIN, 0));
        assertTrue(plucked.part(1.2, 1.4).rms() < plucked.part(0.05, 0.15).rms() / 10);
    }

    @Test
    void theSlowOscillatorMovesPitchAndFilter() {
        final var pitch = start(Lesson.MOTION, 0);
        final var vibrato = play(pitch.with(Control.VCO3_FM_VCO2, 0.01));
        assertTrue(vibrato.inharmonicPart(220, 2000) > play(pitch).inharmonicPart(220, 2000) + 10, "no vibrato");
        final var filter = start(Lesson.MOTION, 1);
        assertTrue(unevenness(filter.with(Control.VCF_FM_VCO2, 0.25)) > unevenness(filter) + 0.1, "no wah-wah");
    }

    @Test
    void theNoiseChangesItsColorAndMakesChance() {
        final var white = start(Lesson.NOISE, 0);
        final var low = play(white.with(Control.NOISE_COLOR, 0));
        assertTrue(brightness(play(white.with(Control.NOISE_COLOR, 1))) > 3 * brightness(low));
        final var chance = start(Lesson.NOISE, 2);
        assertEquals(1, differentPitches(chance));
        final var pitches = differentPitches(chance.with(Control.VCO1_FM_HOLD, 0.5));
        assertTrue(pitches > 5, pitches + " pitches");
    }

    @Test
    void theCableBuildsTheStaircase() {
        final var start = start(Lesson.CABLES, 0);
        assertEquals(1, differentPitches(start));
        assertTrue(differentPitches(start.withCable(Jack.VCO2_SAWTOOTH, Jack.HOLD_IN)) > 5);
        assertEquals(start.withCable(Jack.VCO2_SAWTOOTH, Jack.HOLD_IN), start(Lesson.CABLES, 1));
    }

    private static Patch start(final Lesson lesson, final int index) {
        return new LessonStep(lesson, index).start();
    }

    /// Plays a held key from its start.
    private static Signal attack(final Patch patch) {
        final var player = new Player(patch);
        player.engine().press(A3);
        return player.play(1.5);
    }

    /// Plays a held key after its attack.
    private static Signal play(final Patch patch) {
        final var player = new Player(patch);
        player.engine().press(A3);
        player.play(0.5);
        return player.play(1.5);
    }

    /// Returns how much the volume changes, compared with its mean.
    private static double unevenness(final Patch patch) {
        final var volumes = new ArrayList<Double>();
        final var signal = play(patch);
        for (var time = 0.0; time < 1.4; time += 0.05) {
            volumes.add(signal.part(time, time + 0.05).rms());
        }
        final var statistics = volumes.stream().mapToDouble(Double::doubleValue).summaryStatistics();
        return (statistics.getMax() - statistics.getMin()) / statistics.getAverage();
    }

    /// Returns the part of the power above 500 Hertz.
    private static double brightness(final Signal signal) {
        return signal.power(500, 10_000) / signal.power(20, 10_000);
    }

    private static long differentPitches(final Patch patch) {
        final var player = new Player(patch.with(Control.ECHO_ON, 0).with(Control.REVERB_LEFT, 0));
        player.engine().press(A3);
        player.play(0.5);
        final var signal = player.play(3);
        final var pitches = new ArrayList<Long>();
        for (var time = 0.0; time < 2.9; time += 0.1) {
            // the third part of an octave
            pitches.add(Math.round(3 * Math.log(signal.part(time, time + 0.1).strongestFrequency()) / Math.log(2)));
        }
        return pitches.stream().distinct().count();
    }
}
