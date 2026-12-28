package name.ulbricht.vco2.view;

import javafx.css.PseudoClass;
import javafx.geometry.Point2D;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;

import name.ulbricht.vco2.patch.Jack;

/// A jack of the front panel. Its picture is drawn by the style sheet.
public final class JackView extends Button {

    private static final PseudoClass CHOSEN = PseudoClass.getPseudoClass("chosen");

    private static final double SIZE = 24;

    private Jack jack = Jack.KEYBOARD_CV;

    /// Creates a jack without a purpose; the FXML file sets it.
    public JackView() {
        getStyleClass().add("jack");
    }

    /// {@return the jack}
    public Jack getJack() {
        return this.jack;
    }

    /// Sets the jack.
    ///
    /// @param newJack the jack
    public void setJack(final Jack newJack) {
        this.jack = newJack;
        setAccessibleText(newJack.label());
        setTooltip(new Tooltip(newJack.label()));
    }

    /// Shows whether a cable starts here whose other end is not plugged in.
    void setChosen(final boolean chosen) {
        pseudoClassStateChanged(CHOSEN, chosen);
    }

    /// Returns the center on the front panel.
    Point2D center() {
        return new Point2D(getLayoutX() + SIZE / 2, getLayoutY() + SIZE / 2);
    }
}
