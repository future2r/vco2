package name.ulbricht.vco2.view;

import java.util.EnumSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/// Plays the keyboard with the letters of the computer: the row from A holds the white keys, the row above the black
/// ones. The comma and the period shift them by an octave. In a text field, all of them only write.
final class ComputerKeys {

    /// The letters by semitone. Y and Z are in the same place on an English and on a German keyboard.
    private static final List<Set<KeyCode>> LETTERS = List.of(EnumSet.of(KeyCode.A), EnumSet.of(KeyCode.W),
            EnumSet.of(KeyCode.S), EnumSet.of(KeyCode.E), EnumSet.of(KeyCode.D), EnumSet.of(KeyCode.F),
            EnumSet.of(KeyCode.T), EnumSet.of(KeyCode.G), EnumSet.of(KeyCode.Y, KeyCode.Z), EnumSet.of(KeyCode.H),
            EnumSet.of(KeyCode.U), EnumSet.of(KeyCode.J), EnumSet.of(KeyCode.K), EnumSet.of(KeyCode.O),
            EnumSet.of(KeyCode.L), EnumSet.of(KeyCode.P));

    private static final int OCTAVE = 12;
    private static final int LOWEST = KeyboardView.LOWEST_NOTE;
    private static final int HIGHEST = KeyboardView.HIGHEST_NOTE - OCTAVE;

    private final KeyboardView keyboard;

    /// The note of the letter A.
    private int first = LOWEST + 2 * OCTAVE;

    /// Creates the assignment.
    ///
    /// @param keyboard the keys to hold
    ComputerKeys(final KeyboardView keyboard) {
        this.keyboard = keyboard;
    }

    /// Handles a key of the computer.
    ///
    /// @param event the event; it is consumed if the key has a meaning here
    void handle(final KeyEvent event) {
        if (event.getEventType() == KeyEvent.KEY_RELEASED) {
            // whatever else is held down now, the note has to end
            this.keyboard.hold(event.getCode(), OptionalInt.empty());
        } else if (event.getEventType() == KeyEvent.KEY_PRESSED && !event.isShortcutDown() && !event.isControlDown()
                && !event.isAltDown() && !event.isMetaDown() && !(event.getTarget() instanceof TextInputControl)) {
            press(event);
        }
    }

    private void press(final KeyEvent event) {
        final var code = event.getCode();
        if (code == KeyCode.COMMA) {
            this.first = Math.max(LOWEST, this.first - OCTAVE);
            event.consume();
        } else if (code == KeyCode.PERIOD) {
            this.first = Math.min(HIGHEST, this.first + OCTAVE);
            event.consume();
        }
        for (var semitone = 0; semitone < LETTERS.size(); semitone++) {
            if (LETTERS.get(semitone).contains(code)) {
                // a held key repeats its event: it must not follow a change of the octave
                if (!this.keyboard.isHeldBy(code)) {
                    this.keyboard.hold(code, OptionalInt.of(this.first + semitone));
                }
                event.consume();
            }
        }
    }
}
