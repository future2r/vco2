package name.ulbricht.vco2.view;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.function.IntConsumer;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TouchEvent;
import javafx.scene.layout.Region;

/// The 49 keys. They are held by the mouse, by any number of fingers and by the keys of the computer.
public final class KeyboardView extends Region {

    /// The lowest key as a MIDI note number.
    static final int LOWEST_NOTE = 36;

    /// The highest key as a MIDI note number.
    static final int HIGHEST_NOTE = 84;

    private static final int NOTES_PER_OCTAVE = 12;

    /// The semitones of an octave that have a white key.
    private static final List<Integer> WHITE = List.of(0, 2, 4, 5, 7, 9, 11);

    private static final int WHITE_KEYS = 29;
    private static final double BLACK_WIDTH = 0.58;
    private static final double BLACK_HEIGHT = 0.62;

    private static final PseudoClass HELD = PseudoClass.getPseudoClass("held");
    private static final PseudoClass CHORD = PseudoClass.getPseudoClass("chord");

    /// The keys, the lowest one first.
    private final Label[] keys = new Label[HIGHEST_NOTE - LOWEST_NOTE + 1];

    /// Which note is held by what: the mouse, the number of a finger, or a key of the computer.
    private final Map<Object, Integer> held = new HashMap<>();

    private IntConsumer onPress = _ -> {
    };
    private IntConsumer onRelease = _ -> {
    };

    /// Creates the keyboard.
    public KeyboardView() {
        getStyleClass().add("keyboard");
        for (var note = LOWEST_NOTE; note <= HIGHEST_NOTE; note++) {
            // only the C keys are labeled
            final var key = new Label(note % NOTES_PER_OCTAVE == 0 ? "C" + (note / NOTES_PER_OCTAVE - 1) : "");
            key.getStyleClass().add(isWhite(note) ? "white-key" : "black-key");
            key.setAlignment(Pos.BOTTOM_CENTER);
            this.keys[note - LOWEST_NOTE] = key;
        }
        // the black keys lie on the white ones
        for (final var white : new boolean[] {true, false}) {
            for (var note = LOWEST_NOTE; note <= HIGHEST_NOTE; note++) {
                if (isWhite(note) == white) {
                    getChildren().add(this.keys[note - LOWEST_NOTE]);
                }
            }
        }
        addEventHandler(MouseEvent.MOUSE_PRESSED, this::followMouse);
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::followMouse);
        addEventHandler(MouseEvent.MOUSE_RELEASED, this::followMouse);
        addEventHandler(TouchEvent.TOUCH_PRESSED, this::followFinger);
        addEventHandler(TouchEvent.TOUCH_MOVED, this::followFinger);
        addEventHandler(TouchEvent.TOUCH_RELEASED, this::followFinger);
    }

    private static boolean isWhite(final int note) {
        return WHITE.contains(note % NOTES_PER_OCTAVE);
    }

    /// Sets what happens when a key is pressed.
    ///
    /// @param action gets the MIDI note number
    void setOnPress(final IntConsumer action) {
        this.onPress = action;
    }

    /// Sets what happens when a key is released.
    ///
    /// @param action gets the MIDI note number
    void setOnRelease(final IntConsumer action) {
        this.onRelease = action;
    }

    /// Holds a key and releases the one that was held by the same finger before.
    ///
    /// @param finger what holds the key
    /// @param note   the MIDI note number, or empty for none; notes without a key are ignored
    void hold(final Object finger, final OptionalInt note) {
        final var after = note.isPresent() && note.getAsInt() >= LOWEST_NOTE && note.getAsInt() <= HIGHEST_NOTE
                ? Optional.of(note.getAsInt()) : Optional.<Integer>empty();
        final var before = Optional.ofNullable(this.held.get(finger));
        if (after.equals(before)) {
            return;
        }
        this.held.remove(finger);
        // the new key first, so that sliding to another key does not start the envelopes anew
        after.ifPresent(key -> {
            if (!this.held.containsValue(key)) {
                show(key, true);
                this.onPress.accept(key);
            }
            this.held.put(finger, key);
        });
        before.filter(key -> !this.held.containsValue(key)).ifPresent(key -> {
            show(key, false);
            this.onRelease.accept(key);
        });
    }

    /// Returns whether a finger holds a key.
    ///
    /// @param finger what may hold a key
    boolean isHeldBy(final Object finger) {
        return this.held.containsKey(finger);
    }

    private void show(final int note, final boolean isHeld) {
        this.keys[note - LOWEST_NOTE].pseudoClassStateChanged(HELD, isHeld);
    }

    /// Marks the keys of a chord that sounds on without a hand.
    ///
    /// @param chord the MIDI note numbers
    void showChord(final Set<Integer> chord) {
        for (var note = LOWEST_NOTE; note <= HIGHEST_NOTE; note++) {
            this.keys[note - LOWEST_NOTE].pseudoClassStateChanged(CHORD, chord.contains(note));
        }
    }

    /// Releases all keys.
    void releaseAll() {
        List.copyOf(this.held.keySet()).forEach(finger -> hold(finger, OptionalInt.empty()));
    }

    private void followMouse(final MouseEvent event) {
        // every finger is followed by its own events
        if (!event.isSynthesized()) {
            hold(MouseEvent.ANY, event.isPrimaryButtonDown() ? noteAt(event.getSceneX(), event.getSceneY())
                    : OptionalInt.empty());
        }
        event.consume();
    }

    private void followFinger(final TouchEvent event) {
        final var finger = event.getTouchPoint();
        hold(finger.getId(), event.getEventType() == TouchEvent.TOUCH_RELEASED ? OptionalInt.empty()
                : noteAt(finger.getSceneX(), finger.getSceneY()));
        event.consume();
    }

    private OptionalInt noteAt(final double sceneX, final double sceneY) {
        final var point = sceneToLocal(sceneX, sceneY);
        for (final var white : new boolean[] {false, true}) {
            for (var note = LOWEST_NOTE; note <= HIGHEST_NOTE; note++) {
                final var key = this.keys[note - LOWEST_NOTE];
                if (isWhite(note) == white && key.getLayoutX() <= point.getX()
                        && point.getX() < key.getLayoutX() + key.getWidth() && point.getY() >= 0
                        && point.getY() < key.getHeight()) {
                    return OptionalInt.of(note);
                }
            }
        }
        return OptionalInt.empty();
    }

    @Override
    protected void layoutChildren() {
        final var width = getWidth() / WHITE_KEYS;
        var border = 0.0;
        for (var note = LOWEST_NOTE; note <= HIGHEST_NOTE; note++) {
            final var key = this.keys[note - LOWEST_NOTE];
            if (isWhite(note)) {
                key.resizeRelocate(border, 0, width, getHeight());
                border += width;
            } else {
                key.resizeRelocate(border - width * BLACK_WIDTH / 2, 0, width * BLACK_WIDTH,
                        getHeight() * BLACK_HEIGHT);
            }
        }
    }
}
