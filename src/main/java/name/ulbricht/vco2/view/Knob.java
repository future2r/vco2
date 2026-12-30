package name.ulbricht.vco2.view;

import javafx.scene.control.Skin;
import javafx.scene.control.SkinBase;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;

/// A rotary control. Dragging up or to the right turns it clockwise.
public final class Knob extends PanelSlider {

    /// How far to drag from one end to the other.
    private static final double DISTANCE = 180;

    /// The angle of the pointer at the ends, in degrees from the top.
    private static final double MAX_ANGLE = 135;

    private double startPosition;
    private double startValue;

    /// Creates a knob.
    public Knob() {
        getStyleClass().add("knob");
        addEventHandler(MouseEvent.MOUSE_PRESSED, event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                requestFocus();
                follow(event.getX(), event.getY(), true);
            }
        });
        addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> {
            if (event.isPrimaryButtonDown()) {
                follow(event.getX(), event.getY(), false);
            }
        });
        addEventHandler(KeyEvent.KEY_PRESSED, this::turn);
    }

    @Override
    void follow(final double x, final double y, final boolean pressed) {
        final var position = x - y;
        if (pressed) {
            this.startPosition = position;
            this.startValue = getValue();
        } else {
            adjustValue(this.startValue + (position - this.startPosition) / DISTANCE);
        }
    }

    private void turn(final KeyEvent event) {
        switch (event.getCode()) {
            case UP, RIGHT -> increment();
            case DOWN, LEFT -> decrement();
            case HOME -> adjustValue(0);
            case END -> adjustValue(1);
            default -> {
                return;
            }
        }
        event.consume();
    }

    /// Creates the picture: a dial with a cap and a pointer.
    ///
    /// @return the skin
    @Override
    protected Skin<?> createDefaultSkin() {
        return new DialSkin(this);
    }

    private static final class DialSkin extends SkinBase<Knob> {

        /// The size of the cap, as a part of the dial.
        private static final double CAP = 0.66;

        private final Region dial = new Region();
        private final Region cap = new Region();
        private final Region pointer = new Region();

        DialSkin(final Knob knob) {
            super(knob);
            this.dial.getStyleClass().add("dial");
            this.cap.getStyleClass().add("cap");
            this.pointer.getStyleClass().add("pointer");
            getChildren().setAll(this.dial, this.cap, this.pointer);
            registerChangeListener(knob.valueProperty(), _ -> turnPointer());
            turnPointer();
        }

        private void turnPointer() {
            this.pointer.setRotate((getSkinnable().getValue() * 2 - 1) * MAX_ANGLE);
        }

        @Override
        protected void layoutChildren(final double x, final double y, final double width, final double height) {
            final var size = Math.min(width, height);
            final var left = x + (width - size) / 2;
            final var top = y + (height - size) / 2;
            this.dial.resizeRelocate(left, top, size, size);
            final var edge = size * (1 - CAP) / 2;
            this.cap.resizeRelocate(left + edge, top + edge, size * CAP, size * CAP);
            // as large as the dial, because a node turns around its own center; the style sheet draws only the line
            this.pointer.resizeRelocate(left, top, size, size);
        }
    }
}
