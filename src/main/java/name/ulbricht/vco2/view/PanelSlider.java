package name.ulbricht.vco2.view;

import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TouchEvent;

import name.ulbricht.vco2.patch.Control;

/// A control that moves freely. It follows the mouse, every finger, the mouse wheel and the arrow keys; a double click
/// moves it back to its initial position.
public abstract class PanelSlider extends Slider implements PanelControl {

    /// macOS does not scale the distances of the mouse wheel.
    private static final boolean UNSCALED = System.getProperty("os.name", "").startsWith("Mac");

    private final ScrollNotches notches = new ScrollNotches();
    private Control control = Control.VCA_GAIN;

    /// Creates a control without a purpose; the FXML file sets it.
    PanelSlider() {
        super(0, 1, 0);
        addEventHandler(ScrollEvent.SCROLL, this::scroll);
        addEventHandler(MouseEvent.MOUSE_CLICKED, this::reset);
        // JavaFX turns only the first finger into a mouse: with the others on the keys, a control has to follow itself
        addEventHandler(TouchEvent.TOUCH_PRESSED, this::touch);
        addEventHandler(TouchEvent.TOUCH_MOVED, this::touch);
        addEventHandler(TouchEvent.TOUCH_RELEASED, TouchEvent::consume);
        addEventFilter(MouseEvent.ANY, event -> {
            if (event.isSynthesized()) {
                event.consume();
            }
        });
    }

    /// {@return the control that is moved}
    @Override
    public final Control getControl() {
        return this.control;
    }

    /// Sets the control that is moved.
    ///
    /// @param newControl the control
    public final void setControl(final Control newControl) {
        this.control = newControl;
        setBlockIncrement(newControl.scale().step());
        setValue(newControl.initial());
        setAccessibleText(newControl.label());
        setTooltip(new Tooltip(newControl.label()));
    }

    /// Moves the control; those for frequencies stop at semitones.
    ///
    /// @param newValue the position
    @Override
    public final void adjustValue(final double newValue) {
        super.adjustValue(this.control.scale().snap(Math.clamp(newValue, 0, 1)));
    }

    /// Follows a finger.
    ///
    /// @param x       the position of the finger in this control
    /// @param y       the position of the finger in this control
    /// @param pressed whether the finger has just touched the control
    abstract void follow(double x, double y, boolean pressed);

    private void touch(final TouchEvent event) {
        final var point = event.getTouchPoint();
        final var position = sceneToLocal(point.getSceneX(), point.getSceneY());
        requestFocus();
        follow(position.getX(), position.getY(), event.getEventType() == TouchEvent.TOUCH_PRESSED);
        event.consume();
    }

    private void scroll(final ScrollEvent event) {
        // a finger on the screen scrolls as well, but it already moves the control
        if (!event.isDirect() && !event.isInertia()) {
            final var window = getScene().getWindow();
            final var count = this.notches.take(event, UNSCALED || window == null ? 1 : window.getOutputScaleY());
            if (count != 0) {
                adjustValue(getValue() + count * getBlockIncrement());
            }
        }
        event.consume();
    }

    private void reset(final MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
            setValue(this.control.initial());
        }
    }
}
