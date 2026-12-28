package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

import javafx.event.EventType;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.input.TouchEvent;
import javafx.scene.input.TouchPoint;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KeyboardViewTest {

    private static final double WHITE = 50;

    /// What the keyboard reported: a positive note is pressed, a negative one released.
    private final List<Integer> played = new ArrayList<>();

    @Test
    void theMouseSlidesOverTheKeys() throws Exception {
        Fx.call(() -> {
            final var keyboard = open();
            mouse(keyboard, MouseEvent.MOUSE_PRESSED, WHITE / 2, 200);
            // still the same key
            mouse(keyboard, MouseEvent.MOUSE_DRAGGED, WHITE / 2, 190);
            // the black key between C and D
            mouse(keyboard, MouseEvent.MOUSE_DRAGGED, WHITE, 20);
            mouse(keyboard, MouseEvent.MOUSE_DRAGGED, WHITE * 1.5, 200);
            mouse(keyboard, MouseEvent.MOUSE_RELEASED, WHITE * 1.5, 200);
            return null;
        });
        assertEquals(List.of(36, 37, -36, 38, -37, -38), this.played);
    }

    @Test
    void theLastKeyIsTheHighestC() throws Exception {
        Fx.call(() -> {
            mouse(open(), MouseEvent.MOUSE_PRESSED, WHITE * 28.5, 20);
            return null;
        });
        assertEquals(List.of(84), this.played);
    }

    @Test
    void severalFingersPlayTogether() throws Exception {
        Fx.call(() -> {
            final var keyboard = open();
            touch(keyboard, TouchEvent.TOUCH_PRESSED, 1, WHITE / 2);
            touch(keyboard, TouchEvent.TOUCH_PRESSED, 2, WHITE * 2.5);
            // a second finger on the same key: it sounds until both are gone
            touch(keyboard, TouchEvent.TOUCH_PRESSED, 3, WHITE * 2.5);
            touch(keyboard, TouchEvent.TOUCH_RELEASED, 2, WHITE * 2.5);
            touch(keyboard, TouchEvent.TOUCH_RELEASED, 1, WHITE / 2);
            touch(keyboard, TouchEvent.TOUCH_RELEASED, 3, WHITE * 2.5);
            return null;
        });
        assertEquals(List.of(36, 40, -36, -40), this.played);
    }

    @Test
    void theLettersPlayInTheChosenOctave() throws Exception {
        Fx.call(() -> {
            final var keyboard = open();
            final var keys = new ComputerKeys(keyboard);
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.A, false));
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.PERIOD, false));
            // the repetition of the held key stays in its octave
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.A, false));
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.W, false));
            keys.handle(key(KeyEvent.KEY_RELEASED, KeyCode.A, false));
            keys.handle(key(KeyEvent.KEY_RELEASED, KeyCode.W, false));
            // a shortcut plays nothing
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.S, true));
            for (var count = 0; count < 9; count++) {
                keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.COMMA, false));
            }
            keys.handle(key(KeyEvent.KEY_PRESSED, KeyCode.A, false));
            return null;
        });
        assertEquals(List.of(60, 73, -60, -73, 36), this.played);
    }

    @Test
    void allKeysAreReleasedAtOnce() throws Exception {
        Fx.call(() -> {
            final var keyboard = open();
            keyboard.hold("a", OptionalInt.of(50));
            keyboard.hold("b", OptionalInt.of(50));
            keyboard.hold("c", OptionalInt.of(200));
            keyboard.releaseAll();
            return null;
        });
        assertEquals(List.of(50, -50), this.played);
    }

    private KeyboardView open() {
        final var keyboard = new KeyboardView();
        keyboard.setOnPress(this.played::add);
        keyboard.setOnRelease(note -> this.played.add(-note));
        final var scene = new Scene(keyboard, WHITE * 29, 211);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return keyboard;
    }

    private static void mouse(final KeyboardView keyboard, final EventType<MouseEvent> type, final double x,
            final double y) {
        final var down = type != MouseEvent.MOUSE_RELEASED;
        keyboard.fireEvent(new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false, false, down,
                false, false, false, false, true, new PickResult(keyboard, x, y)));
    }

    private static void touch(final KeyboardView keyboard, final EventType<TouchEvent> type, final int finger,
            final double x) {
        final var point = new TouchPoint(finger, TouchPoint.State.PRESSED, x, 200, x, 200, keyboard, null);
        keyboard.fireEvent(new TouchEvent(type, point, List.of(point), 0, false, false, false, false));
    }

    private static KeyEvent key(final EventType<KeyEvent> type, final KeyCode code, final boolean control) {
        return new KeyEvent(type, "", "", code, false, control, false, false);
    }
}
