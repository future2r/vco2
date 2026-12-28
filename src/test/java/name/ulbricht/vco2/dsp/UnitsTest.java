package name.ulbricht.vco2.dsp;

import java.util.function.DoubleSupplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The units beside the synthesizer.
class UnitsTest {

    private static final double RATE = 48_000;

    @Test
    void theStringsPlayChordsInThreeOctaves() {
        final var strings = new StringMachine(RATE);
        strings.setTimes(0.01, 0.1);
        strings.press(57);
        strings.press(64);
        final var signal = Signal.record(RATE, 1.4, () -> strings.next(0.3, 0.8, 0.5));
        for (final var frequency : new double[] {110, 164.81, 220, 329.63, 440, 659.26}) {
            assertTrue(signal.amplitude(frequency) > 0.01, frequency + " Hz");
        }
        assertTrue(signal.amplitude(261.63) < 0.002);

        strings.release(57);
        Signal.record(RATE, 0.5, () -> strings.next(0.3, 0.8, 0.5));
        final var rest = Signal.record(RATE, 1.4, () -> strings.next(0.3, 0.8, 0.5));
        assertTrue(rest.amplitude(220) < 0.001 && rest.amplitude(329.63) > 0.05);
        strings.releaseAll();
        Signal.record(RATE, 0.5, () -> strings.next(0.3, 0.8, 0.5));
        assertTrue(Signal.record(RATE, 0.1, () -> strings.next(0.3, 0.8, 0.5)).peak() < 1e-4);
    }

    @Test
    void theStringsRiseSlowly() {
        final var strings = new StringMachine(RATE);
        strings.setTimes(1, 0.1);
        strings.press(60);
        final var signal = Signal.record(RATE, 1.5, () -> strings.next(0, 1, 0));
        assertEquals(0.25, signal.part(0.2, 0.3).rms() / signal.part(1.1, 1.4).rms(), 0.05);
    }

    @Test
    void theEnsembleSpreadsOneVoice() {
        final var tone = tone(440, 0.5);
        final var ensemble = new Ensemble(RATE);
        final var right = new double[1];
        final var left = Signal.record(RATE, 1.4, () -> {
            ensemble.next(tone.getAsDouble(), 1);
            right[0] = Math.max(right[0], Math.abs(ensemble.left() - ensemble.right()));
            return ensemble.left();
        });
        assertTrue(right[0] > 0.1);
        // the swinging delays spread the tone over the frequencies beside it
        assertTrue(left.amplitude(440) < 0.45);
        assertTrue(left.rms() > 0.1 && left.peak() < 1);
    }

    @Test
    void withoutAmountTheEffectsChangeNothing() {
        final var tone = tone(440, 0.5);
        final var ensemble = new Ensemble(RATE);
        final var phaser = new Phaser(RATE);
        final var echo = new TapeEcho(RATE);
        for (var sample = 0; sample < 10_000; sample++) {
            final var input = tone.getAsDouble();
            ensemble.next(input, 0);
            phaser.next(input, input, 1, 1, 0);
            echo.next(input, input, 0.1, 0.9, 0);
            assertEquals(input, ensemble.left(), 1e-12);
            assertEquals(input, phaser.right(), 1e-12);
            assertEquals(input, echo.left(), 1e-12);
        }
    }

    /// Noise shows where the notches are: they wander.
    @Test
    void thePhaserMovesNotches() {
        final var noise = new Noise(RATE, 1);
        final var phaser = new Phaser(RATE);
        final var signal = Signal.record(RATE, 2, () -> {
            final var input = noise.random() * 0.3;
            phaser.next(input, input, 0.5, 0.5, 1);
            return phaser.left();
        });
        final var low = signal.part(0, 0.15);
        final var high = signal.part(0.93, 1.07);
        final var before = low.power(550, 650) / low.power(5000, 7000);
        final var after = high.power(550, 650) / high.power(5000, 7000);
        assertTrue(after / before > 3 || before / after > 3, before + " " + after);
    }

    @Test
    void theEchoRepeatsAndFades() {
        final var echo = new TapeEcho(RATE);
        final var time = new int[1];
        final var signal = Signal.record(RATE, 1.2, () -> {
            final var input = time[0]++ < 480 ? 0.8 * Math.sin(time[0] * 0.05) : 0;
            echo.next(input, 0, 0.25, 0.6, 1);
            return echo.left();
        });
        final var first = signal.part(0.25, 0.265).peak();
        final var second = signal.part(0.5, 0.515).peak();
        assertTrue(signal.part(0.05, 0.24).peak() < 1e-6);
        assertTrue(first > 0.4 && second > 0.2 && second < first * 0.7, first + " " + second);
        assertEquals(0, echo.right());
    }

    @Test
    void theEchoNeverHowlsWithoutLimit() {
        final var tone = tone(300, 1);
        final var echo = new TapeEcho(RATE);
        final var signal = Signal.record(RATE, 10, () -> {
            final var input = tone.getAsDouble();
            echo.next(input, input, 0.05, 1, 1);
            return echo.left();
        });
        assertTrue(signal.peak() <= 2);
    }

    @ParameterizedTest
    @EnumSource
    void everyDrumSoundsAndDecays(final DrumKit.Drum drum) {
        final var kit = new DrumKit(RATE);
        assertEquals(0, kit.next());
        kit.hit(drum);
        final var signal = Signal.record(RATE, 2, kit::next);
        assertTrue(signal.peak() > 0.1 && signal.peak() < 1, drum + " " + signal.peak());
        assertEquals(0, signal.part(1.6, 2).peak());
    }

    private static DoubleSupplier tone(final double frequency, final double level) {
        final var time = new int[1];
        return () -> level * Math.sin(2 * Math.PI * frequency * time[0]++ / RATE);
    }
}
