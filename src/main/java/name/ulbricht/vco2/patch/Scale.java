package name.ulbricht.vco2.patch;

/// What the positions of a control, from 0 to 1, mean.
public enum Scale {

    /// A level from closed to fully open.
    LEVEL(0, 1, false),

    /// A switch with two positions.
    SWITCH(0, 1, false),

    /// A switch with three positions.
    THREE_WAY_SWITCH(0, 2, false),

    /// The initial frequency of an oscillator or filter in Hertz.
    FREQUENCY(10, 10_000, true),

    /// A fine tuning in octaves.
    FINE_TUNE(-2.0 / 12, 2.0 / 12, false),

    /// The part of the period in which a pulse is high.
    PULSE_WIDTH(0.1, 0.9, false),

    /// The time of an attack in seconds.
    ATTACK_TIME(0.002, 5, true),

    /// The time of a decay or release in seconds.
    FALL_TIME(0.01, 10, true),

    /// The time constant of the lag processor or portamento in seconds.
    LAG_TIME(0.0005, 1, true),

    /// The beats per second of the internal clock.
    CLOCK_RATE(0.2, 30, true),

    /// The position between left and right.
    PAN(-1, 1, false),

    /// How many volts of the keyboard belong to an octave.
    INTERVAL(0, 2, false),

    /// The pitch of a step of the sequencer in semitones above the lowest key.
    STEP(0, 24, false),

    /// The beats per minute.
    TEMPO(60, 200, false),

    /// How often per second a phaser wanders up and down.
    PHASER_RATE(0.05, 8, true),

    /// The time between two echoes in seconds.
    ECHO_TIME(0.05, 0.8, true);

    /// The position of [#FREQUENCY] at which an oscillator plays the note of the key: 65.4 Hz, the C of the lowest key.
    public static final double LOWEST_KEY = FREQUENCY.toPosition(440 * Math.pow(2, -33.0 / 12));

    private static final double SEMITONE = Math.log(2) / 12 / Math.log(1000);

    private final double min;
    private final double max;
    private final boolean exponential;

    Scale(final double min, final double max, final boolean exponential) {
        this.min = min;
        this.max = max;
        this.exponential = exponential;
    }

    /// Converts a position to what it means.
    ///
    /// @param position the position from 0 to 1
    /// @return the value
    public double toValue(final double position) {
        return this.exponential ? this.min * Math.pow(this.max / this.min, position)
                : this.min + (this.max - this.min) * position;
    }

    /// Finds the position for a value.
    ///
    /// @param value the value
    /// @return the position from 0 to 1, the nearest end if the value is outside the scale
    public double toPosition(final double value) {
        // a logarithm needs a positive number
        final var position = this.exponential
                ? Math.log(Math.max(value, this.min) / this.min) / Math.log(this.max / this.min)
                : (value - this.min) / (this.max - this.min);
        return Math.clamp(position, 0, 1);
    }

    /// {@return how far a turn of the mouse wheel or an arrow key moves the control: a semitone for a
    /// frequency, a whole number for a step and the tempo}
    public double step() {
        return switch (this) {
            case FREQUENCY -> SEMITONE;
            case STEP, TEMPO -> 1 / (this.max - this.min);
            default -> 0.02;
        };
    }

    /// Finds the next position at which a control stops. A frequency stops at the notes of the keyboard, so that
    /// oscillators are easily tuned to intervals; a step and the tempo at whole numbers.
    ///
    /// @param position the position from 0 to 1
    /// @return the position from 0 to 1
    public double snap(final double position) {
        return switch (this) {
            case FREQUENCY -> Math.clamp(LOWEST_KEY + Math.rint((position - LOWEST_KEY) / SEMITONE) * SEMITONE, 0, 1);
            case STEP, TEMPO -> toPosition(Math.rint(toValue(position)));
            default -> position;
        };
    }

    /// {@return the number of positions of a switch, or 0 for a control that moves freely}
    public int positions() {
        return switch (this) {
            case SWITCH -> 2;
            case THREE_WAY_SWITCH -> 3;
            default -> 0;
        };
    }
}
