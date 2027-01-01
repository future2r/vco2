package name.ulbricht.vco2.dsp;

/// The instruments of an early rhythm machine. Each one is a decaying tone, decaying noise or both.
public final class DrumKit {

    /// An instrument.
    public enum Drum {

        /// A deep drum whose tone falls.
        BASS_DRUM(52, 1.6, 0.11, 0.9, 0.01, 0, 0),

        /// A drum with a rattle.
        SNARE_DRUM(185, 0.3, 0.05, 0.35, 0.07, 0.35, 1800),

        /// Two small cymbals that are pressed together.
        HI_HAT(0, 0, 0.01, 0, 0.022, 0.3, 7000),

        /// A cymbal that rings.
        CYMBAL(0, 0, 0.01, 0, 0.13, 0.2, 6000),

        /// A drum played with the hands.
        CONGA(205, 0.15, 0.07, 0.45, 0.01, 0, 0),

        /// Two wooden sticks.
        CLAVES(2450, 0, 0.014, 0.3, 0.01, 0, 0),

        /// A rattle.
        MARACAS(0, 0, 0.01, 0, 0.013, 0.28, 5500);

        private final double frequency;
        private final double fall;
        private final double toneTime;
        private final double toneLevel;
        private final double noiseTime;
        private final double noiseLevel;
        private final double corner;

        /// Creates an instrument.
        ///
        /// @param frequency  the frequency of the tone in Hertz
        /// @param fall       how much higher it starts, as a part of the frequency
        /// @param toneTime   the time constant in seconds with which the tone decays
        /// @param toneLevel  the peak of the tone
        /// @param noiseTime  the time constant in seconds with which the noise decays
        /// @param noiseLevel the peak of the noise
        /// @param corner     the frequency in Hertz below which the noise is taken away
        Drum(final double frequency, final double fall, final double toneTime, final double toneLevel,
                final double noiseTime, final double noiseLevel, final double corner) {
            this.frequency = frequency;
            this.fall = fall;
            this.toneTime = toneTime;
            this.toneLevel = toneLevel;
            this.noiseTime = noiseTime;
            this.noiseLevel = noiseLevel;
            this.corner = corner;
        }
    }

    /// The level from which on an instrument is silent.
    private static final double SILENT = 1e-4;

    private static final long SEED = 1976;

    private final double sampleRate;
    private final Noise noise;
    private final Voice[] voices = new Voice[Drum.values().length];

    /// Creates a silent kit.
    ///
    /// @param sampleRate the samples per second
    public DrumKit(final double sampleRate) {
        this.sampleRate = sampleRate;
        this.noise = new Noise(sampleRate, SEED);
        for (final var drum : Drum.values()) {
            this.voices[drum.ordinal()] = new Voice(drum);
        }
    }

    /// Hits an instrument.
    ///
    /// @param drum the instrument
    public void hit(final Drum drum) {
        this.voices[drum.ordinal()].hit();
    }

    /// Computes the next sample.
    ///
    /// @return the sample; several loud instruments at once can exceed 1
    public double next() {
        final var white = this.noise.random();
        var sum = 0.0;
        for (final var voice : this.voices) {
            sum += voice.next(white);
        }
        return sum;
    }

    private final class Voice {

        private final Drum drum;
        private final double toneFactor;
        private final double noiseFactor;
        private final double lowPass;
        private double tone;
        private double rattle;
        private double phase;
        private double low;

        Voice(final Drum drum) {
            this.drum = drum;
            this.toneFactor = Math.exp(-1 / (drum.toneTime * DrumKit.this.sampleRate));
            this.noiseFactor = Math.exp(-1 / (drum.noiseTime * DrumKit.this.sampleRate));
            this.lowPass = 1 - Math.exp(-2 * Math.PI * drum.corner / DrumKit.this.sampleRate);
        }

        void hit() {
            // a tone that still sounds goes on, a new one starts at 0: neither of them clicks
            if (this.tone == 0) {
                this.phase = 0;
            }
            this.tone = this.drum.toneLevel;
            this.rattle = this.drum.noiseLevel;
        }

        double next(final double white) {
            var sample = 0.0;
            if (this.tone > 0) {
                final var height = this.tone / this.drum.toneLevel;
                this.phase = Phase.wrap(this.phase + this.drum.frequency
                        * (1 + this.drum.fall * height * height * height) / DrumKit.this.sampleRate);
                sample = Math.sin(2 * Math.PI * this.phase) * this.tone;
                this.tone = this.tone < SILENT ? 0 : this.tone * this.toneFactor;
            }
            if (this.rattle > 0) {
                this.low += (white - this.low) * this.lowPass;
                sample += (white - this.low) * this.rattle;
                this.rattle = this.rattle < SILENT ? 0 : this.rattle * this.noiseFactor;
            }
            return sample;
        }
    }
}
