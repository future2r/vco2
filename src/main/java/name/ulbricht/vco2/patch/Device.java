package name.ulbricht.vco2.patch;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

/// One of the synthesizers of a piece, unchangeable.
///
/// @param name  the name the user gave it
/// @param patch its positions and cables
/// @param held  the keys of the chord that sounds on without a hand, as MIDI note numbers
public record Device(String name, Patch patch, Set<Integer> held) {

    /// The most keys a chord can have.
    public static final int MAX_HELD = 16;

    /// The longest name.
    public static final int MAX_NAME = 60;

    /// A device that is switched off.
    static final Device OFF = new Device("", Patch.INITIAL.with(Control.DEVICE_ON, 0));

    private static final int HIGHEST_KEY = 127;

    /// Creates a device.
    ///
    /// @param name  the name; blanks around it and what does not fit in one line are removed, a long one is cut off
    /// @param patch the positions and cables
    /// @param held  the keys
    /// @throws IllegalArgumentException if there are too many keys or one that does not exist
    public Device {
        final var line = name.replaceAll("\\p{Cntrl}", " ").strip();
        name = line.substring(0, line.offsetByCodePoints(0, Math.min(MAX_NAME, line.codePointCount(0, line.length()))))
                .strip();
        if (held.size() > MAX_HELD || held.stream().anyMatch(key -> key < 0 || key > HIGHEST_KEY)) {
            throw new IllegalArgumentException("These keys cannot be held: " + held);
        }
        held = Collections.unmodifiableSet(new TreeSet<>(held));
    }

    /// Creates a device without a held chord.
    ///
    /// @param name  the name
    /// @param patch the positions and cables
    public Device(final String name, final Patch patch) {
        this(name, patch, Set.of());
    }

    /// Returns a device with another name.
    ///
    /// @param newName the name
    /// @return the new device
    public Device withName(final String newName) {
        return new Device(newName, this.patch, this.held);
    }

    /// Returns a device with other positions and cables.
    ///
    /// @param newPatch the patch
    /// @return the new device
    public Device withPatch(final Patch newPatch) {
        return new Device(this.name, newPatch, this.held);
    }

    /// Returns a device with another chord.
    ///
    /// @param newHeld the keys
    /// @return the new device
    public Device withHeld(final Set<Integer> newHeld) {
        return new Device(this.name, this.patch, newHeld);
    }

    /// {@return whether it is switched on}
    public boolean isOn() {
        return this.patch.get(Control.DEVICE_ON) > 0.5;
    }
}
