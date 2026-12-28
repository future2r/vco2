package name.ulbricht.vco2.engine;

/// Finds out which key sounds: the one pressed last of those that are held. Used by the render thread only.
final class Keyboard {

    /// The lowest key, C2 as a MIDI note number. It gives 0 volts.
    static final int LOWEST_KEY = 36;

    /// How many keys can be held at once; more are ignored.
    private static final int MAX_HELD = 16;

    private final int[] held = new int[MAX_HELD];
    private int count;
    private int note = LOWEST_KEY;
    private boolean triggered;

    /// Presses a key.
    ///
    /// @param key the MIDI note number
    void press(final int key) {
        remove(key);
        if (this.count < MAX_HELD) {
            this.held[this.count++] = key;
            this.note = key;
            this.triggered = true;
        }
    }

    /// Releases a key. If it sounded, the one pressed before sounds again.
    ///
    /// @param key the MIDI note number
    void release(final int key) {
        remove(key);
        if (this.count > 0) {
            this.note = this.held[this.count - 1];
        }
    }

    /// Releases all keys.
    void releaseAll() {
        this.count = 0;
    }

    private void remove(final int key) {
        var kept = 0;
        for (var index = 0; index < this.count; index++) {
            if (this.held[index] != key) {
                this.held[kept++] = this.held[index];
            }
        }
        this.count = kept;
    }

    /// Returns the voltage of the key that sounds or sounded last, one volt per octave.
    double volts() {
        return (this.note - LOWEST_KEY) / 12.0;
    }

    /// Returns whether a key is held.
    boolean isHeld() {
        return this.count > 0;
    }

    /// Returns whether a key was pressed since the last call.
    boolean takeTrigger() {
        final var result = this.triggered;
        this.triggered = false;
        return result;
    }
}
