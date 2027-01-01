package name.ulbricht.vco2;

import javafx.application.Preloader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import name.ulbricht.vco2.view.SplashPane;

/// Shows a part of the front panel until the application reports that its window is visible.
public final class SplashScreen extends Preloader {

    private Stage stage;

    /// Creates the splash screen; JavaFX calls this before [#start(Stage)].
    public SplashScreen() {
        // all set-up happens in start(Stage)
    }

    @Override
    public void start(final Stage primaryStage) {
        this.stage = primaryStage;
        primaryStage.initStyle(StageStyle.UNDECORATED);
        primaryStage.setTitle(Messages.format("application.title"));
        AppIcons.apply(primaryStage);
        primaryStage.setScene(new Scene(new SplashPane()));
        primaryStage.centerOnScreen();
        primaryStage.show();
    }

    @Override
    public void handleApplicationNotification(final PreloaderNotification info) {
        this.stage.hide();
    }
}
