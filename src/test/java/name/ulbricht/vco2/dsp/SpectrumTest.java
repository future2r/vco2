package name.ulbricht.vco2.dsp;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Measures sine waves whose frequency and level are known.
class SpectrumTest {

    private static final double SAMPLE_RATE = 48_000;
    private static final double LOWEST = 50;
    private static final double HIGHEST = 12_800;

    /// Ten for every octave.
    private static final int COUNT = 81;

    private final Spectrum spectrum = new Spectrum(SAMPLE_RATE, LOWEST, HIGHEST, COUNT);

    private double[] measure(final double frequency, final double amplitude) {
        final var samples = new float[Spectrum.SIZE];
        for (var index = 0; index < samples.length; index++) {
            samples[index] = (float) (amplitude * Math.sin(2 * Math.PI * frequency * index / SAMPLE_RATE));
        }
        final var levels = new double[COUNT];
        this.spectrum.measure(samples, levels);
        return levels;
    }

    @Test
    void everyFrequencyIsFoundWithItsLevel() {
        for (var number = 0; number < COUNT; number += 10) {
            final var levels = measure(LOWEST * Math.pow(2, number / 10.0), 0.1);
            final var loudest = IntStream.range(0, COUNT).boxed()
                    .max((one, other) -> Double.compare(levels[one], levels[other])).orElseThrow();
            assertEquals(number, loudest, 1);
            // between two bins, the window loses up to 1.5 decibels
            assertEquals(-20, levels[number], 1.5);
        }
    }

    @Test
    void otherFrequenciesAreQuiet() {
        final var levels = measure(800, 1);
        for (var number = 0; number < COUNT; number++) {
            if (Math.abs(number - 40) >= 5) {
                assertTrue(levels[number] < -60, number + ": " + levels[number]);
            }
        }
    }

    @Test
    void silenceHasALevel() {
        for (final var level : measure(100, 0)) {
            assertEquals(Spectrum.SILENCE, level);
        }
    }
}
