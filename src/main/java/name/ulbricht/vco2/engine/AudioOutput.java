package name.ulbricht.vco2.engine;

import java.util.List;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;
import java.util.stream.Stream;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.SourceDataLine;

/// Plays an engine on the audio output of the system. The output sets the pace: writing to it waits until there is
/// room.
///
/// When headphones or loudspeakers are plugged in or out, the sound moves to the device that is the default one then. A
/// device that is gone lets the render thread wait forever; a second thread notices that and opens the output again.
public final class AudioOutput implements AutoCloseable {

    /// How many blocks the output buffers, about 50 milliseconds: a key is heard that much later, but the sound does
    /// not break off when the system or the virtual machine holds up the render thread for a moment.
    private static final int BUFFERED_BLOCKS = 19;

    private static final int BYTES_PER_FRAME = 4;
    private static final AudioFormat FORMAT = new AudioFormat(Engine.SAMPLE_RATE, 16, 2, true, false);
    private static final long BLOCK_NANOS = 1_000_000_000L * Engine.BLOCK / Engine.SAMPLE_RATE;

    /// How many blocks the sound fades out before the output is closed, which would crackle otherwise.
    private static final int FADE_BLOCKS = 16;

    /// How long a thread may take to end, in milliseconds.
    private static final long END_TIME = 1000;

    /// The time between two looks at the devices, in milliseconds. It is much longer than what the output buffers.
    private static final long CHECK_TIME = 500;

    /// After how many looks without progress a device counts as gone. A wireless one may take a moment to start.
    private static final int PATIENCE = 3;

    private final Engine engine;
    private final Device device;
    private final Supplier<List<String>> devices;
    private final Thread thread;
    private final Thread watcher;

    /// The output, which is closed while there is no device.
    private volatile SourceDataLine line;

    /// The number of blocks the output has taken. Only the render thread changes it.
    private volatile long written;
    private volatile boolean closing;

    /// Opens the default device.
    interface Device {

        /// Opens a new line to the device that is the default one now.
        ///
        /// @return the open line, not yet started
        /// @throws LineUnavailableException if the device is in use
        /// @throws IllegalArgumentException if there is no device
        SourceDataLine open() throws LineUnavailableException;
    }

    /// Starts to play.
    ///
    /// @param engine  the engine
    /// @param device  opens the output
    /// @param devices the names of all devices
    /// @throws LineUnavailableException if the device is in use
    /// @throws IllegalArgumentException if there is no device
    AudioOutput(final Engine engine, final Device device, final Supplier<List<String>> devices)
            throws LineUnavailableException {
        this.engine = engine;
        this.device = device;
        this.devices = devices;
        this.line = device.open();
        this.thread = new Thread(this::play, "audio");
        this.thread.setDaemon(true);
        this.thread.setPriority(Thread.MAX_PRIORITY);
        this.watcher = new Thread(this::watch, "audio devices");
        this.watcher.setDaemon(true);
        this.line.start();
        this.thread.start();
        this.watcher.start();
    }

    /// Opens the audio output and starts to play.
    ///
    /// @param engine the engine, which must not be rendered by anyone else
    /// @return the output
    /// @throws IllegalStateException if there is no audio output or it is in use
    public static AudioOutput open(final Engine engine) {
        try {
            return new AudioOutput(engine, AudioOutput::openDefault, AudioOutput::names);
        } catch (final LineUnavailableException | IllegalArgumentException e) {
            // without any output device, the format is an illegal argument
            throw new IllegalStateException("The audio output is not available", e);
        }
    }

    private static SourceDataLine openDefault() throws LineUnavailableException {
        final var line = AudioSystem.getSourceDataLine(FORMAT);
        line.open(FORMAT, BUFFERED_BLOCKS * Engine.BLOCK * BYTES_PER_FRAME);
        return line;
    }

    private static List<String> names() {
        return Stream.of(AudioSystem.getMixerInfo()).map(Mixer.Info::getName).toList();
    }

    /// Opens the output again when the devices have changed or the current one takes nothing any more.
    private void watch() {
        var known = this.devices.get();
        var before = this.written;
        var idle = 0;
        while (!this.closing) {
            try {
                Thread.sleep(CHECK_TIME);
            } catch (InterruptedException _) {
                // the output is being closed
                return;
            }
            final var found = this.devices.get();
            final var taken = this.written;
            idle = taken == before ? idle + 1 : 0;
            if (!this.closing && (idle == PATIENCE || !found.equals(known))) {
                reopen();
                idle = 0;
            }
            known = found;
            before = taken;
        }
    }

    /// Lets go of the device before it opens the default one, because the system would hand out the same one again.
    private void reopen() {
        release(this.line);
        try {
            final var opened = this.device.open();
            opened.start();
            this.line = opened;
        } catch (LineUnavailableException | IllegalArgumentException _) {
            // there is no device at the moment: the next look tries it again
        }
    }

    private static void release(final SourceDataLine line) {
        line.stop();
        line.close();
    }

    private void play() {
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        final var bytes = new byte[Engine.BLOCK * BYTES_PER_FRAME];
        var fade = FADE_BLOCKS;
        var blocks = 1L;
        while (fade > 0) {
            this.engine.render(left, right);
            final var before = fade;
            if (this.closing) {
                fade--;
            }
            encode(left, right, (double) before / FADE_BLOCKS, (double) fade / FADE_BLOCKS, bytes);
            if (this.line.write(bytes, 0, bytes.length) == bytes.length) {
                this.written = blocks++;
            } else {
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
        this.watcher.interrupt();
        try {
            this.watcher.join(END_TIME);
            this.thread.join(END_TIME);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
        // a device that hangs would never play the rest
        if (!this.thread.isAlive()) {
            this.line.drain();
        }
        release(this.line);
    }
}
