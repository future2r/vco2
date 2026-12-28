/// VCO₂: a virtual analog synthesizer.
///
/// The only runtime dependency besides the JDK is JavaFX.
@SuppressWarnings("module") // the name ends with a digit, like the product
module name.ulbricht.vco2 {
    requires java.desktop;
    requires java.prefs;

    requires javafx.controls;
    requires javafx.fxml;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.vco2 to javafx.graphics;

    opens name.ulbricht.vco2.patch to javafx.fxml;
    opens name.ulbricht.vco2.view to javafx.fxml;
}
