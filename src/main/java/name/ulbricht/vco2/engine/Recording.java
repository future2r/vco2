package name.ulbricht.vco2.engine;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

/// Records what an engine plays as a WAV file. The render thread only leaves the samples in a buffer; a thread of its
/// own writes them.
public final class Recording {

    /// How many samples of each channel the buffer holds, a power of two: 2.7 seconds.
    private static final int CAPACITY = 1 << 17;

    /// The time between two looks into the buffer, in milliseconds.
    private static final long PAUSE = 50;

    private static final int HEADER = 44;
    private static final int BYTES_PER_FRAME = 4;

    /// How many samples of each channel fit in a file, more than six hours.
    private static final long MAX_FRAMES = (0xFFFF_FFFFL - HEADER) / BYTES_PER_FRAME / Engine.BLOCK * Engine.BLOCK;

    private final Engine engine;
    private final Path file;
    private final FileChannel channel;
    private final Thread thread;
    private final float[] left = new float[CAPACITY];
    private final float[] right = new float[CAPACITY];

    // each is changed by one side only; writing it publishes what was done before
    private volatile long played;
    private volatile long stored;
    private volatile boolean ending;
    private volatile IOException failure;

    private Recording(final Engine engine, final Path file) throws IOException {
        this.engine = engine;
        this.file = file;
        this.channel = FileChannel.open(file, StandardOpenOption.WRITE);
        this.thread = new Thread(this::store, "recording");
        this.thread.setDaemon(true);
    }

    /// Starts to record in a temporary file.
    ///
    /// @param engine the engine
    /// @return the recording
    /// @throws IOException if the file cannot be created
    public static Recording start(final Engine engine) throws IOException {
        final var file = Files.createTempFile("vco2-", ".wav");
        try {
            final var recording = new Recording(engine, file);
            recording.thread.start();
            engine.record(Optional.of(recording));
            return recording;
        } catch (final IOException e) {
            Files.deleteIfExists(file);
            throw e;
        }
    }

    /// Appends a block. The render thread calls this: if the disk does not keep up, the block is dropped, because the
    /// only alternative would be to wait.
    ///
    /// @param leftSamples  the samples of the left channel
    /// @param rightSamples the samples of the right channel
    void write(final float[] leftSamples, final float[] rightSamples) {
        final var position = this.played;
        if (position - this.stored + leftSamples.length <= CAPACITY && position < MAX_FRAMES) {
            final var index = (int) position & CAPACITY - 1;
            System.arraycopy(leftSamples, 0, this.left, index, leftSamples.length);
            System.arraycopy(rightSamples, 0, this.right, index, rightSamples.length);
            this.played = position + leftSamples.length;
        }
    }

    /// {@return how long the recording is, in seconds}
    public double seconds() {
        return (double) this.played / Engine.SAMPLE_RATE;
    }

    private void store() {
        final var leftBlock = new float[Engine.BLOCK];
        final var rightBlock = new float[Engine.BLOCK];
        final var bytes = new byte[Engine.BLOCK * BYTES_PER_FRAME];
        try {
            this.channel.position(HEADER);
            while (true) {
                // look at this first: what was played before the end has to be written
                final var last = this.ending;
                while (this.stored < this.played) {
                    final var index = (int) this.stored & CAPACITY - 1;
                    System.arraycopy(this.left, index, leftBlock, 0, leftBlock.length);
                    System.arraycopy(this.right, index, rightBlock, 0, rightBlock.length);
                    AudioOutput.encode(leftBlock, rightBlock, 1, 1, bytes);
                    writeFully(ByteBuffer.wrap(bytes));
                    this.stored += Engine.BLOCK;
                }
                if (last) {
                    return;
                }
                Thread.sleep(PAUSE);
            }
        } catch (final IOException e) {
            this.failure = e;
        } catch (InterruptedException _) {
            // nobody interrupts this thread; the file ends here
            Thread.currentThread().interrupt();
        }
    }

    private void writeFully(final ByteBuffer buffer) throws IOException {
        while (buffer.hasRemaining()) {
            this.channel.write(buffer);
        }
    }

    /// Ends the recording and completes the file.
    ///
    /// @return the temporary file, which belongs to the caller now
    /// @throws IOException if writing failed at any time; the file is gone then
    public Path stop() throws IOException {
        this.engine.record(Optional.empty());
        this.ending = true;
        try (this.channel) {
            this.thread.join();
            if (this.failure != null) {
                throw this.failure;
            }
            this.channel.position(0);
            writeFully(header(this.stored * BYTES_PER_FRAME));
            return this.file;
        } catch (final IOException e) {
            this.channel.close();
            Files.deleteIfExists(this.file);
            throw e;
        } catch (final InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private static ByteBuffer header(final long size) {
        final var header = ByteBuffer.allocate(HEADER).order(ByteOrder.LITTLE_ENDIAN);
        header.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt((int) (size + HEADER - 8));
        header.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        // uncompressed, two channels, 16 bits
        header.putShort((short) 1).putShort((short) 2).putInt(Engine.SAMPLE_RATE)
                .putInt(Engine.SAMPLE_RATE * BYTES_PER_FRAME).putShort((short) BYTES_PER_FRAME).putShort((short) 16);
        header.put("data".getBytes(StandardCharsets.US_ASCII)).putInt((int) size);
        return header.flip();
    }
}
