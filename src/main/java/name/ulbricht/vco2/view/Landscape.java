package name.ulbricht.vco2.view;

import java.util.Arrays;

import name.ulbricht.vco2.dsp.Spectrum;
import name.ulbricht.vco2.engine.Engine;

/// The spectrum of the last seconds as heights from 0 to 1. Time passes in rows with consecutive numbers: the rows up
/// to the current time are fixed, the ones after it show the present sound, and the landscape ends [#ROWS] rows ago.
final class Landscape {

    /// The lowest frequency in Hertz.
    static final double LOWEST = 40;

    /// The highest frequency in Hertz.
    static final double HIGHEST = 10_000;

    /// The number of frequencies.
    static final int BANDS = 160;

    /// The rows of a second.
    static final int ROWS_PER_SECOND = 30;

    /// How many rows are shown.
    static final int ROWS = 7 * ROWS_PER_SECOND;

    /// The levels at the height 0 and 1, in decibels.
    private static final double FLOOR = -80;
    private static final double TOP = -5;

    /// More rows than are shown, so that the oldest ones can end between two rows.
    private final float[][] heights = new float[ROWS + 2][BANDS];
    private final float[] present = new float[BANDS];
    private final double[] levels = new double[BANDS];
    private final Spectrum spectrum = new Spectrum(Engine.SAMPLE_RATE, LOWEST, HIGHEST, BANDS);

    private double now = ROWS;

    /// Creates a flat landscape.
    Landscape() {
        // silence
    }

    /// Returns where a frequency is.
    ///
    /// @param frequency the frequency in Hertz
    /// @return the position from 0 for the lowest to 1 for the highest one
    static double position(final double frequency) {
        return Math.log(frequency / LOWEST) / Math.log(HIGHEST / LOWEST);
    }

    /// Lets time pass.
    ///
    /// @param seconds the time since the last call
    /// @param samples the [Spectrum#SIZE] samples played last
    void advance(final double seconds, final float[] samples) {
        this.spectrum.measure(samples, this.levels);
        for (var band = 0; band < BANDS; band++) {
            this.present[band] = (float) Math.clamp((this.levels[band] - FLOOR) / (TOP - FLOOR), 0, 1);
        }
        final var before = (long) this.now;
        // after a long pause, everything shows the present
        this.now += seconds * ROWS_PER_SECOND;
        for (var row = Math.max(before + 1, (long) this.now - this.heights.length + 1); row <= this.now; row++) {
            System.arraycopy(this.present, 0, row(row), 0, BANDS);
        }
    }

    /// Flattens everything.
    void clear() {
        Arrays.fill(this.present, 0);
        for (final var row : this.heights) {
            Arrays.fill(row, 0);
        }
    }

    private float[] row(final long number) {
        return this.heights[(int) (number % this.heights.length)];
    }

    /// {@return the current time in rows}
    double now() {
        return this.now;
    }

    /// {@return the time at which the landscape ends, in rows}
    double end() {
        return this.now - ROWS;
    }

    /// Returns how old a row is.
    ///
    /// @param number the number of the row
    /// @return the age in rows, from 0 to [#ROWS]
    double age(final long number) {
        return Math.clamp(this.now - number, 0, ROWS);
    }

    /// Returns a height. Before its end, the landscape goes on with the height at the end.
    ///
    /// @param number the number of the row
    /// @param band   the number of the frequency
    /// @return the height from 0 to 1
    float height(final long number, final int band) {
        if (number > this.now) {
            return this.present[band];
        }
        final var end = end();
        if (number >= end) {
            return row(number)[band];
        }
        final var last = (long) end;
        final var part = (float) (end - last);
        return row(last)[band] * (1 - part) + row(last + 1)[band] * part;
    }
}
