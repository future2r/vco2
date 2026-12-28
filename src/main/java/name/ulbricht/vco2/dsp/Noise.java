package name.ulbricht.vco2.dsp;

/// A noise generator whose color goes from white over pink to a slow, dark rumble. The same seed gives the same noise.
public final class Noise {

    /// The corner frequency in Hertz above which the darkest noise falls off.
    private static final double RUMBLE_FREQUENCY = 30;

    /// Factors that give the three colors about the same loudness.
    private static final double WHITE_LEVEL = 0.6;
    private static final double PINK_LEVEL = 0.22;
    private static final double RUMBLE_LEVEL = 14;

    private final double rumbleFactor;
    private long state;
    private double rumble;

    // the low-passes whose sum is pink noise (after Paul Kellet)
    private double pink0;
    private double pink1;
    private double pink2;

    /// Creates a generator.
    ///
    /// @param sampleRate the samples per second
    /// @param seed       what the noise is computed from
    public Noise(final double sampleRate, final long seed) {
        this.rumbleFactor = 1 - Math.exp(-2 * Math.PI * RUMBLE_FREQUENCY / sampleRate);
        // the generator would stay at 0
        this.state = seed == 0 ? 1 : seed;
    }

    /// Computes the next sample.
    ///
    /// @param color 0 for a dark rumble, 0.5 for pink and 1 for white noise
    /// @return the sample, mostly between -1 and 1
    public double next(final double color) {
        final var white = random();
        this.pink0 = 0.99765 * this.pink0 + white * 0.0990460;
        this.pink1 = 0.96300 * this.pink1 + white * 0.2965164;
        this.pink2 = 0.57000 * this.pink2 + white * 1.0526913;
        this.rumble += (white - this.rumble) * this.rumbleFactor;

        final var pink = (this.pink0 + this.pink1 + this.pink2 + white * 0.1848) * PINK_LEVEL;
        return color < 0.5
                ? mix(this.rumble * RUMBLE_LEVEL, pink, 2 * color)
                : mix(pink, white * WHITE_LEVEL, 2 * color - 1);
    }

    /// Computes the next random number.
    ///
    /// @return a number between -1 and 1
    public double random() {
        // xorshift: no object, no lock
        this.state ^= this.state << 13;
        this.state ^= this.state >>> 7;
        this.state ^= this.state << 17;
        return (this.state >> 11) * 0x1.0p-52;
    }

    private static double mix(final double first, final double second, final double part) {
        return first + (second - first) * part;
    }
}
