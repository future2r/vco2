package name.ulbricht.vco2.view;

import javafx.geometry.Orientation;

/// A slider of the front panel.
public final class Fader extends PanelSlider {

    /// The width of the thumb, which stays within the control at both ends.
    private static final double THUMB = 20;

    /// Creates a slider.
    public Fader() {
        getStyleClass().add("fader");
    }

    @Override
    void follow(final double x, final double y, final boolean pressed) {
        adjustValue(getOrientation() == Orientation.VERTICAL
                ? 1 - (y - THUMB / 2) / (getHeight() - THUMB)
                : (x - THUMB / 2) / (getWidth() - THUMB));
    }
}
