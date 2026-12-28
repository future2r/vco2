package name.ulbricht.vco2.engine;

import java.util.concurrent.locks.LockSupport;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/// Plays an engine on the audio output of the system. The output sets the pace: writing to it waits until there is
/// room.
public final class AudioOutput implements AutoCloseable {

    /// How many blocks the output buffers, about 43 milliseconds: a key is heard that much later, but the sound does
    /// not break off when the system or the virtual machine holds up the render thread for a moment.
    private static final int BUFFERED_BLOCKS = 16;

    private static final int BYTES_PER_FRAME = 4;
    private static final AudioFormat FORMAT = new AudioFormat(Engine.SAMPLE_RATE, 16, 2, true, false);
    private static final long BLOCK_NANOS = 1_000_000_000L * Engine.BLOCK / Engine.SAMPLE_RATE;

    /// How many blocks the sound fades out before the output is closed, which would crackle otherwise.
    private static final int FADE_BLOCKS = 16;

    /// How long the render thread may take to end, in milliseconds.
    private static final long END_TIME = 1000;

    private final Engine engine;
    private final SourceDataLine line;
    private final Thread thread;
    private volatile boolean closing;

    /// Starts to play.
    ///
    /// @param engine the engine
    /// @param line   the open output
    AudioOutput(final Engine engine, final SourceDataLine line) {
        this.engine = engine;
        this.line = line;
        this.thread = new Thread(this::play, "audio");
        this.thread.setDaemon(true);
        this.thread.setPriority(Thread.MAX_PRIORITY);
        line.start();
        this.thread.start();
    }

    /// Opens the audio output and starts to play.
    ///
    /// @param engine the engine, which must not be rendered by anyone else
    /// @return the output
    /// @throws IllegalStateException if there is no audio output or it is in use
    public static AudioOutput open(final Engine engine) {
        try {
            final var line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, BUFFERED_BLOCKS * Engine.BLOCK * BYTES_PER_FRAME);
            return new AudioOutput(engine, line);
        } catch (final LineUnavailableException | IllegalArgumentException e) {
            // without any output device, the format is an illegal argument
            throw new IllegalStateException("The audio output is not available", e);
        }
    }

    private void play() {
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        final var bytes = new byte[Engine.BLOCK * BYTES_PER_FRAME];
        var fade = FADE_BLOCKS;
        while (fade > 0) {
            this.engine.render(left, right);
            final var before = fade;
            if (this.closing) {
                fade--;
            }
            encode(left, right, (double) before / FADE_BLOCKS, (double) fade / FADE_BLOCKS, bytes);
            final var written = this.line.write(bytes, 0, bytes.length);
            if (written < bytes.length) {
                // a device that was unplugged no longer sets the pace: do not occupy the processor
                LockSupport.parkNanos(BLOCK_NANOS);
            }
        }
    }

    /// Writes samples as signed 16 bit numbers, lower byte first, and changes their volume evenly.
    ///
    /// @param left  the samples of the left channel
    /// @param right the samples of the right channel
    /// @param from  the volume at the start
    /// @param to    the volume at the end
    /// @param bytes gets the result
    static void encode(final float[] left, final float[] right, final double from, final double to,
            final byte[] bytes) {
        for (var index = 0; index < left.length; index++) {
            final var volume = from + (to - from) * index / left.length;
            encode(left[index] * volume, bytes, index * BYTES_PER_FRAME);
            encode(right[index] * volume, bytes, index * BYTES_PER_FRAME + 2);
        }
    }

    private static void encode(final double sample, final byte[] bytes, final int index) {
        final var value = (int) Math.rint(sample * Short.MAX_VALUE);
        bytes[index] = (byte) value;
        bytes[index + 1] = (byte) (value >> 8);
    }

    /// Fades the sound out and releases the audio output.
    @Override
    public void close() {
        this.closing = true;
        try {
            this.thread.join(END_TIME);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
        // a device that hangs would never play the rest
        if (!this.thread.isAlive()) {
            this.line.drain();
        }
        this.line.stop();
        this.line.close();
    }
}
