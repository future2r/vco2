package name.ulbricht.vco2.dsp;

import java.util.Map;
import java.util.function.ToDoubleFunction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OscillatorTest {

    private static final double RATE = 96_000;

    private static final Map<String, ToDoubleFunction<Oscillator>> WAVES = Map.of(
            "sawtooth", Oscillator::sawtooth, "pulse", Oscillator::pulse, "square", Oscillator::square,
            "triangle", Oscillator::triangle, "sine", Oscillator::sine);

    @ParameterizedTest
    @ValueSource(doubles = {27.5, 440, 2093})
    void everyWaveHasTheFrequencyAndStaysInItsRange(final double frequency) {
        WAVES.forEach((name, wave) -> {
            final var signal = play(frequency, 0.3, wave);
            assertEquals(frequency, signal.strongestFrequency(), frequency * 0.0005 + 0.05, name);
            assertTrue(signal.peak() > 0.95 && signal.peak() < 1.05, name + " " + signal.peak());
        });
    }

    @Test
    void theHarmonicsAreThoseOfTheWave() {
        final var fundamental = 200.0;
        final var sawtooth = play(fundamental, 0.5, Oscillator::sawtooth);
        final var square = play(fundamental, 0.5, Oscillator::square);
        final var triangle = play(fundamental, 0.5, Oscillator::triangle);
        for (var harmonic = 1; harmonic <= 9; harmonic++) {
            final var odd = harmonic % 2;
            assertEquals(2 / Math.PI / harmonic, sawtooth.amplitude(harmonic * fundamental), 0.002);
            assertEquals(odd * 4 / Math.PI / harmonic, square.amplitude(harmonic * fundamental), 0.002);
            assertEquals(odd * 8 / Math.PI / Math.PI / harmonic / harmonic,
                    triangle.amplitude(harmonic * fundamental), 0.002);
        }
    }

    @Test
    void theWidthOfThePulseIsItsMean() {
        for (final var width : new double[] {0.1, 0.5, 0.9}) {
            assertEquals(2 * width - 1, play(400, width, Oscillator::pulse).mean(), 0.002);
        }
    }

    /// High notes must not bring tones that are no harmonics. A wave with sharp steps would bring far more of them.
    @ParameterizedTest
    @ValueSource(doubles = {1046.5, 3951})
    void thereIsHardlyAnyAliasing(final double frequency) {
        WAVES.forEach((name, wave) -> {
            final var part = play(frequency, 0.3, wave).inharmonicPart(frequency, 20_000);
            assertTrue(part < -50, name + " " + part);
        });
        final var phase = new double[1];
        final var sharp = Signal.record(RATE, 1, () -> {
            phase[0] = (phase[0] + frequency / RATE) % 1;
            return 2 * phase[0] - 1;
        });
        assertTrue(sharp.inharmonicPart(frequency, 20_000) > -45);
    }

    @Test
    void extremeFrequenciesAreHarmless() {
        for (final var frequency : new double[] {-100, 0, 0.03, 1e9, Double.POSITIVE_INFINITY}) {
            WAVES.forEach((name, wave) ->
                    assertTrue(play(frequency, 0.5, wave).peak() < 1.6, name + " " + frequency));
        }
    }

    private static Signal play(final double frequency, final double width, final ToDoubleFunction<Oscillator> wave) {
        final var oscillator = new Oscillator(RATE);
        return Signal.record(RATE, 1, () -> {
            oscillator.next(frequency, width);
            return wave.applyAsDouble(oscillator);
        });
    }
}
