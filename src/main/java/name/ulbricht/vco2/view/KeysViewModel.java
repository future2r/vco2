package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Piece;

/// The keys, which play the chosen device, and the chords the devices hold. A held chord sounds from the moment it is
/// played and starts and stops with the sequencers.
public final class KeysViewModel {

    private final MainViewModel main;
    private final Engine engine;

    /// The keys that are pressed at the moment.
    private final Set<Integer> pressed = new TreeSet<>();

    /// For every device whether it keeps the chord played next.
    private final List<BooleanProperty> holding = new ArrayList<>();

    /// Creates the keys, none of them pressed.
    ///
    /// @param main   holds the piece
    /// @param engine plays the keys
    KeysViewModel(final MainViewModel main, final Engine engine) {
        this.main = main;
        this.engine = engine;
        for (var number = 0; number < Piece.DEVICES; number++) {
            final var device = number;
            final var property = new SimpleBooleanProperty(this, "holding");
            property.subscribe((_, isHolding) -> hold(device, isHolding));
            this.holding.add(property);
        }
    }

    /// Returns whether a device keeps the chord it plays, so that the hands are free.
    ///
    /// @param device the number of the device from 0
    /// @return the property
    public BooleanProperty holdingProperty(final int device) {
        return this.holding.get(device);
    }

    /// Presses a key of the chosen device. If it holds a chord, the first new key replaces it and the others join.
    ///
    /// @param key the MIDI note number
    public void press(final int key) {
        final var device = this.main.getDevice();
        if (this.holding.get(device).get()) {
            final var chord = new TreeSet<Integer>();
            if (this.pressed.isEmpty()) {
                chordOf(device).forEach(old -> this.engine.release(device, old));
            } else {
                chord.addAll(chordOf(device));
            }
            if (chord.size() < Device.MAX_HELD) {
                chord.add(key);
            }
            setChord(device, chord);
        }
        this.pressed.add(key);
        this.engine.press(device, key);
    }

    /// Releases a key of the chosen device. It sounds on if it belongs to the held chord.
    ///
    /// @param key the MIDI note number
    public void release(final int key) {
        final var device = this.main.getDevice();
        if (this.pressed.remove(key) && !chordOf(device).contains(key)) {
            this.engine.release(device, key);
        }
    }

    /// Releases all keys and the button for the manual start. Held chords sound on.
    public void releaseAll() {
        Set.copyOf(this.pressed).forEach(this::release);
        this.engine.setManualStart(this.main.getDevice(), false);
    }

    private void hold(final int device, final boolean isHolding) {
        final var chosen = device == this.main.getDevice();
        if (!isHolding) {
            final var chord = chordOf(device);
            setChord(device, Set.of());
            chord.stream().filter(key -> !chosen || !this.pressed.contains(key))
                    .forEach(key -> this.engine.release(device, key));
        } else if (chosen && chordOf(device).isEmpty()) {
            setChord(device, this.pressed.stream().limit(Device.MAX_HELD).collect(Collectors.toSet()));
        }
    }

    /// Lets all held chords sound or be silent.
    ///
    /// @param sounding whether they sound
    void playChords(final boolean sounding) {
        for (var device = 0; device < Piece.DEVICES; device++) {
            for (final var key : chordOf(device)) {
                if (sounding) {
                    this.engine.press(device, key);
                } else if (device != this.main.getDevice() || !this.pressed.contains(key)) {
                    this.engine.release(device, key);
                }
            }
        }
    }

    /// Follows a new piece: chords that are no longer in it end, new ones sound if the sequencers run.
    ///
    /// @param before the piece before
    void replaceChords(final Piece before) {
        for (var device = 0; device < Piece.DEVICES; device++) {
            final var old = before.device(device).held();
            final var current = chordOf(device);
            if (!old.equals(current)) {
                for (final var key : old) {
                    this.engine.release(device, key);
                }
                if (this.main.runningProperty().get()) {
                    for (final var key : current) {
                        this.engine.press(device, key);
                    }
                }
                this.holding.get(device).set(!current.isEmpty());
            }
        }
    }

    private Set<Integer> chordOf(final int device) {
        return this.main.getPiece().device(device).held();
    }

    private void setChord(final int device, final Set<Integer> chord) {
        this.main.setHeld(device, chord);
    }
}
