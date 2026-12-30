package name.ulbricht.vco2.engine;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Patch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordingTest {

    @TempDir
    private Path folder;

    @Test
    void theFileContainsWhatWasPlayed() throws Exception {
        final var player = new Player(Patch.INITIAL.with(Control.VCA_GAIN, 1).with(Control.VCF_VCO3, 1)
                .with(Control.MIXER_PAN, 0.2));
        final var recording = Recording.start(player.engine());
        final var played = player.playStereo(1);
        assertEquals(1, recording.seconds(), 0.01);
        final var file = Files.move(recording.stop(), this.folder.resolve("x.wav"));
        // this is not recorded any more
        player.play(0.1);

        final var bytes = Files.readAllBytes(file);
        try (var stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(bytes))) {
            assertEquals(new AudioFormat(Engine.SAMPLE_RATE, 16, 2, true, false).toString(),
                    stream.getFormat().toString());
            assertEquals(played.left().samples().length, stream.getFrameLength());
            final var samples = new short[2 * (int) stream.getFrameLength()];
            ByteBuffer.wrap(stream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
            final var expected = new short[samples.length];
            for (var index = 0; index < expected.length / 2; index++) {
                expected[2 * index] = (short) Math.round(played.left().samples()[index] * Short.MAX_VALUE);
                expected[2 * index + 1] = (short) Math.round(played.right().samples()[index] * Short.MAX_VALUE);
            }
            assertArrayEquals(expected, samples);
        }
        assertEquals(bytes.length - 8, ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt(4));
    }

    @Test
    void anEmptyRecordingIsAValidFile() throws Exception {
        final var file = Recording.start(new Engine()).stop();
        try (var stream = AudioSystem.getAudioInputStream(new ByteArrayInputStream(Files.readAllBytes(file)))) {
            assertEquals(0, stream.getFrameLength());
        } finally {
            Files.delete(file);
        }
    }
}
