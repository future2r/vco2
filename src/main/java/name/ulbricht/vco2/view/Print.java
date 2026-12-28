package name.ulbricht.vco2.view;

import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;

/// A text printed on the front panel, centered around a point.
public final class Print extends Text {

    private static final String FAMILY = "Arial";

    /// How much narrower than usual the letters are.
    private static final double NARROW = 0.82;

    /// How much closer than usual the lines are, compared to the size of the letters.
    private static final double LINE_SPACING = -0.13;

    private double centerX;
    private double centerY;
    private double size = 12;

    /// Creates an empty text.
    public Print() {
        getStyleClass().add("print");
        setTextAlignment(TextAlignment.CENTER);
        setScaleX(NARROW);
        setSize(this.size);
        layoutBoundsProperty().subscribe(this::place);
    }

    private void place() {
        final var bounds = getLayoutBounds();
        setTranslateX(this.centerX - bounds.getCenterX());
        setTranslateY(this.centerY - bounds.getCenterY());
    }

    /// {@return the horizontal center}
    public double getCenterX() {
        return this.centerX;
    }

    /// Sets the horizontal center.
    ///
    /// @param newCenterX the coordinate on the panel
    public void setCenterX(final double newCenterX) {
        this.centerX = newCenterX;
        place();
    }

    /// {@return the vertical center}
    public double getCenterY() {
        return this.centerY;
    }

    /// Sets the vertical center.
    ///
    /// @param newCenterY the coordinate on the panel
    public void setCenterY(final double newCenterY) {
        this.centerY = newCenterY;
        place();
    }

    /// {@return the size of the letters}
    public double getSize() {
        return this.size;
    }

    /// Sets the size of the letters.
    ///
    /// @param newSize the size
    public void setSize(final double newSize) {
        this.size = newSize;
        setFont(Font.font(FAMILY, FontWeight.BOLD, newSize));
        setLineSpacing(newSize * LINE_SPACING);
    }
}
