package name.ulbricht.vco2;

import javafx.application.Application;

/// Entry point.
public final class Main {

    private Main() {
    }

    /// Launches the JavaFX application.
    ///
    /// @param args command line arguments, passed on to JavaFX
    public static void main(final String[] args) {
        System.setProperty("javafx.preloader", SplashScreen.class.getName());
        Application.launch(Vco2App.class, args);
    }
}
