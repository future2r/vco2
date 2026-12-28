package name.ulbricht.vco2.view;

import javafx.scene.input.ScrollEvent;

/// Counts the notches of the mouse wheel. A touch pad reports many small distances instead, which are added up.
final class ScrollNotches {

    /// The distance of one notch, unless the system is set to another one.
    private static final double NOTCH = 40;

    /// Rounding errors of the distance, in notches.
    private static final double TOLERANCE = 1e-6;

    private double rest;

    /// Adds the distance of an event and takes the completed notches.
    ///
    /// @param event the event
    /// @param scale the scale of the display, by which JavaFX has divided the distance
    /// @return the number of notches, negative if the wheel is turned down
    int take(final ScrollEvent event, final double scale) {
        final var byLines = event.getTextDeltaYUnits() == ScrollEvent.VerticalTextScrollUnits.LINES
                && event.getMultiplierY() > 0;
        final var distance = event.getDeltaY() * scale / (byLines ? event.getMultiplierY() : NOTCH);
        // after turning back, the rest would swallow a notch
        this.rest = distance * this.rest < 0 ? distance : this.rest + distance;
        final var notches = (int) (this.rest + Math.copySign(TOLERANCE, this.rest));
        this.rest -= notches;
        return notches;
    }
}
