package name.ulbricht.vco2.engine;

/// Hands what happens at the keyboard over to the render thread, in order and without a lock. One thread writes and one
/// thread reads.
final class EventQueue {

    /// The result of [#read()] if nothing has happened.
    static final int NONE = Integer.MIN_VALUE;

    /// A power of two, so that a position is turned into an index by a mask.
    private static final int CAPACITY = 256;

    private final int[] events = new int[CAPACITY];

    // each is changed by one side only; writing it publishes what was done before
    private volatile int written;
    private volatile int read;

    /// Appends an event, or drops it if the reader does not keep up. The only alternative would be to wait.
    ///
    /// @param event the event
    void write(final int event) {
        final var position = this.written;
        if (position - this.read < CAPACITY) {
            this.events[position & CAPACITY - 1] = event;
            this.written = position + 1;
        }
    }

    /// Takes the next event.
    ///
    /// @return the event or [#NONE]
    int read() {
        final var position = this.read;
        if (position == this.written) {
            return NONE;
        }
        final var event = this.events[position & CAPACITY - 1];
        this.read = position + 1;
        return event;
    }
}
