package name.ulbricht.vco2.library;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.Player;
import name.ulbricht.vco2.patch.Control;

import static org.junit.jupiter.api.Assertions.assertTrue;

/// Records every sound of the library to listen to it, with a picture of its spectrum over time:
/// `mvnw test -Dtest=SamplesTest -Dsamples=target/samples`.
@EnabledIfSystemProperty(named = "samples", matches = ".+")
class SamplesTest {

    private static final int HEIGHT = 300;
    private static final double PICTURE_STEP = 0.02;
    private static final double LOWEST_FREQUENCY = 40;
    private static final double OCTAVES = 9;

    /// Keys that are held together for some seconds, with a pause before the next ones.
    private record Tone(double seconds, double pause, Integer... keys) {
    }

    @ParameterizedTest
    @EnumSource
    void record(final Sound sound) throws IOException {
        final var folder = Files.createDirectories(Path.of(System.getProperty("samples")));
        final var name = sound.name().toLowerCase(Locale.ROOT).replace('_', '-');
        final var player = new Player(sound.load());
        final var recorder = new Recorder(player);
        switch (sound) {
            case OXYGENE_LEAD, SINGING_LEAD, BASIC, POPCORN, MAGIC_FLY, SUPERNATURE, AXEL_F ->
                recorder.play(List.of(new Tone(0.7, 0.05, 57), new Tone(0.3, 0.05, 64), new Tone(1.1, 0.1, 62),
                        new Tone(0.3, 0.05, 60), new Tone(0.3, 0.05, 59), new Tone(1.6, 0.2, 60),
                        new Tone(0.3, 0.05, 69), new Tone(2.2, 0, 67)));
            case OXYGENE_WAVES, WIND, PULSATING -> recorder.play(List.of(new Tone(14, 0, 57)));
            case OXYGENE_STRINGS, EQUINOXE_STRINGS -> recorder.play(List.of(new Tone(3.5, 0, 45, 57, 60, 64),
                    new Tone(3.5, 0, 41, 57, 60, 65), new Tone(3.5, 0, 43, 55, 59, 62),
                    new Tone(4, 0, 45, 57, 60, 64)));
            case TRILL, REVERSED -> recorder.play(List.of(new Tone(2.5, 0.1, 57), new Tone(2.5, 0.1, 64),
                    new Tone(3, 0, 52)));
            case METAL_BELL -> recorder.play(List.of(new Tone(2.5, 0, 57), new Tone(2.5, 0, 64),
                    new Tone(4, 0, 52)));
            case SYNTHETIC_DRUM -> recorder.play(List.of(new Tone(0.4, 0.1, 45), new Tone(0.4, 0.1, 45),
                    new Tone(0.2, 0.05, 57), new Tone(0.2, 0.05, 52), new Tone(0.4, 0.1, 45), new Tone(0.9, 0.1, 40)));
            case SEQUENCER_BASS, EQUINOXE_SEQUENCE, ON_THE_RUN, PULSTAR, I_FEEL_LOVE, CHASE, CROCKETTS_THEME,
                 STRANGER_THINGS -> {
                player.engine().setSequencerRunning(true);
                recorder.rest(7.75);
                player.engine().move(Control.RHYTHM_ON, 1);
                // only heard if the strings are on
                List.of(48, 60, 63, 67).forEach(player.engine()::press);
                recorder.rest(7.75);
                player.engine().move(Control.RHYTHM_ON, 0);
                player.engine().releaseAll();
                player.engine().setSequencerRunning(false);
            }
            default -> recorder.rest(12);
        }
        recorder.rest(3);

        recorder.writeSound(folder.resolve(name + ".wav"));
        writePicture(recorder.left(), folder.resolve(name + ".png"));
        assertTrue(recorder.left().peak() > 0.1);
    }

    /// Time runs to the right, the frequency up; every octave is equally high. The range from dark to bright is 80 dB.
    private static void writePicture(final Signal signal, final Path file) throws IOException {
        final var size = 4096;
        final var columns = (int) ((signal.samples().length - size) / signal.sampleRate() / PICTURE_STEP);
        final var picture = new BufferedImage(columns, HEIGHT, BufferedImage.TYPE_BYTE_GRAY);
        for (var x = 0; x < columns; x++) {
            final var start = x * PICTURE_STEP;
            final var spectrum = signal.part(start, start + size / signal.sampleRate()).powerSpectrum();
            for (var y = 0; y < HEIGHT; y++) {
                final var from = bin(y, spectrum.length, signal.sampleRate());
                final var to = Math.max(from + 1, bin(y + 1, spectrum.length, signal.sampleRate()));
                var strongest = 0.0;
                for (var bin = from; bin < Math.min(to, spectrum.length); bin++) {
                    strongest = Math.max(strongest, spectrum[bin]);
                }
                final var level = Math.clamp((10 * Math.log10(strongest + 1e-20) + 90) / 80, 0, 1);
                picture.getRaster().setSample(x, HEIGHT - 1 - y, 0, (int) (level * 255));
            }
        }
        ImageIO.write(picture, "png", file.toFile());
    }

    private static int bin(final int y, final int bins, final double sampleRate) {
        final var frequency = LOWEST_FREQUENCY * Math.pow(2, OCTAVES * y / HEIGHT);
        return (int) (frequency / (sampleRate / 2) * bins);
    }

    private static final class Recorder {

        private static final int MAX_SECONDS = 60;

        private final Player player;
        private final double[] left = new double[MAX_SECONDS * Engine.SAMPLE_RATE];
        private final double[] right = new double[MAX_SECONDS * Engine.SAMPLE_RATE];
        private int length;

        Recorder(final Player player) {
            this.player = player;
        }

        void play(final List<Tone> tones) {
            for (final var tone : tones) {
                for (final var key : tone.keys()) {
                    this.player.engine().press(key);
                }
                rest(tone.seconds());
                this.player.engine().releaseAll();
                if (tone.pause() > 0) {
                    rest(tone.pause());
                }
            }
        }

        void rest(final double seconds) {
            final var part = this.player.playStereo(seconds);
            final var count = part.left().samples().length;
            System.arraycopy(part.left().samples(), 0, this.left, this.length, count);
            System.arraycopy(part.right().samples(), 0, this.right, this.length, count);
            this.length += count;
        }

        Signal left() {
            return new Signal(Engine.SAMPLE_RATE, this.left).part(0, (double) this.length / Engine.SAMPLE_RATE);
        }

        void writeSound(final Path file) throws IOException {
            final var bytes = new byte[this.length * 4];
            for (var index = 0; index < this.length; index++) {
                put(bytes, index * 4, this.left[index]);
                put(bytes, index * 4 + 2, this.right[index]);
            }
            final var format = new AudioFormat(Engine.SAMPLE_RATE, 16, 2, true, false);
            try (var stream = new AudioInputStream(new ByteArrayInputStream(bytes), format, this.length)) {
                AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file.toFile());
            }
        }

        private static void put(final byte[] bytes, final int index, final double sample) {
            final var value = (int) Math.rint(sample * Short.MAX_VALUE);
            bytes[index] = (byte) value;
            bytes[index + 1] = (byte) (value >> 8);
        }
    }
}
