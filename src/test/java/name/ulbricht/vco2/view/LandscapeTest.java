package name.ulbricht.vco2.view;

import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.dsp.Spectrum;
import name.ulbricht.vco2.engine.Engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Lets time pass and looks at the heights.
class LandscapeTest {

    private static final double ROW = 1.0 / Landscape.ROWS_PER_SECOND;

    private final Landscape landscape = new Landscape();

    private static float[] tone(final double frequency) {
        final var samples = new float[Spectrum.SIZE];
        for (var index = 0; index < samples.length; index++) {
            samples[index] = (float) Math.sin(2 * Math.PI * frequency * index / Engine.SAMPLE_RATE) / 2;
        }
        return samples;
    }

    private static float[] silence() {
        return new float[Spectrum.SIZE];
    }

    private int highest(final long row) {
        return IntStream.range(0, Landscape.BANDS).boxed().max((one, other) ->
                Float.compare(this.landscape.height(row, one), this.landscape.height(row, other))).orElseThrow();
    }

    private double sum(final long row) {
        return IntStream.range(0, Landscape.BANDS).mapToDouble(band -> this.landscape.height(row, band)).sum();
    }

    @Test
    void aToneIsAMountainAtItsFrequency() {
        this.landscape.advance(ROW, tone(1000));
        final var present = (long) this.landscape.now() + 1;
        assertEquals(Landscape.position(1000) * (Landscape.BANDS - 1), highest(present), 1);
        assertTrue(this.landscape.height(present, highest(present)) > 0.9);
        assertEquals(0, this.landscape.height(present, 0));
    }

    @Test
    void whatWasHeardMovesBackAndVanishes() {
        this.landscape.advance(ROW, tone(1000));
        final var row = (long) this.landscape.now();
        final var height = sum(row);
        for (var count = 0; count < Landscape.ROWS - 1; count++) {
            this.landscape.advance(ROW, silence());
            assertEquals(height, sum(row));
        }
        assertEquals(0, sum(row + 1));
        assertEquals(Landscape.ROWS - 1, this.landscape.age(row), 0.001);
        this.landscape.advance(3 * ROW, silence());
        assertEquals(0, sum(row));
        assertEquals(Landscape.ROWS, this.landscape.age(row));
    }

    /// Between two rows, the end is between their heights.
    @Test
    void theEndMovesEvenly() {
        this.landscape.advance(ROW, tone(1000));
        final var row = (long) this.landscape.now();
        final var height = sum(row);
        this.landscape.advance(ROW * Landscape.ROWS, silence());
        assertEquals(height, sum(row), 0.01);
        this.landscape.advance(ROW * 0.25, silence());
        assertEquals(height * 0.75, sum(row), 0.01);
    }

    @Test
    void aLongPauseShowsThePresent() {
        this.landscape.advance(3600, tone(200));
        final var height = sum((long) this.landscape.now() + 1);
        for (var row = (long) Math.ceil(this.landscape.end()); row <= this.landscape.now(); row++) {
            assertEquals(height, sum(row));
        }
        this.landscape.clear();
        assertEquals(0, sum((long) this.landscape.now()));
        assertEquals(0, sum((long) this.landscape.now() + 1));
    }
}
