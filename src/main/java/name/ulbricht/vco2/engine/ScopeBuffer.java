package name.ulbricht.vco2.engine;

/// Keeps the samples played last, so that they can be drawn. The render thread writes without a lock; a reader that is
/// overtaken by it sees at worst one picture with a jump.
public final class ScopeBuffer {

    /// How many samples are kept, a power of two.
    public static final int CAPACITY = 16_384;

    private final float[] samples = new float[CAPACITY];

    /// Changed by the render thread only; writing it publishes the samples written before.
    private volatile long written;

    /// Creates an empty buffer.
    public ScopeBuffer() {
        // silence
    }

    /// Appends a block, both channels mixed.
    ///
    /// @param left  the samples of the left channel
    /// @param right the samples of the right channel
    void write(final float[] left, final float[] right) {
        final var position = this.written;
        for (var index = 0; index < left.length; index++) {
            this.samples[(int) (position + index) & CAPACITY - 1] = (left[index] + right[index]) / 2;
        }
        this.written = position + left.length;
    }

    /// Copies the last samples.
    ///
    /// @param target gets the samples, the latest at the end; at most half of [#CAPACITY]
    public void read(final float[] target) {
        final var first = this.written - target.length;
        for (var index = 0; index < target.length; index++) {
            target[index] = this.samples[(int) (first + index) & CAPACITY - 1];
        }
    }
}
