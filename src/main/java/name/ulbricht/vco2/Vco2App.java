package name.ulbricht.vco2;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.vco2.engine.AudioOutput;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.settings.Settings;
import name.ulbricht.vco2.settings.SettingsStore;
import name.ulbricht.vco2.settings.WindowState;
import name.ulbricht.vco2.view.MainView;
import name.ulbricht.vco2.view.MainViewController;
import name.ulbricht.vco2.view.SoundViewModel;

/// The JavaFX application; [Main] launches it.
public final class Vco2App extends Application {

    private static final double WINDOW_WIDTH = 1500;
    private static final double WINDOW_HEIGHT = 1060;
    private static final double MIN_WINDOW_WIDTH = 900;
    private static final double MIN_WINDOW_HEIGHT = 640;

    /// The part of the window that has to be on a screen, so that it can be reached with the mouse.
    private static final double MIN_VISIBLE_SIZE = 100;

    private final Engine engine = new Engine();
    private Optional<AudioOutput> output = Optional.empty();
    private final SettingsStore store = new SettingsStore();
    private SoundViewModel sounds;
    private Stage stage;

    /// The window as it is, or as it was before it was maximized or filled the screen.
    private WindowState window;

    /// Creates the application; JavaFX calls this before [#start(Stage)].
    public Vco2App() {
        // all set-up happens in start(Stage)
    }

    @Override
    public void start(final Stage primaryStage) throws IOException {
        final var settings = this.store.load();
        final var loader = MainView.load(this.engine);
        final Parent root = loader.getRoot();
        final var viewModel = loader.<MainViewController>getController().getViewModel();
        this.sounds = viewModel.sounds();
        this.sounds.setRecentFiles(settings.recent());
        this.stage = primaryStage;

        // On small or highly scaled screens, leave room for the title bar and the taskbar.
        final var screen = Screen.getPrimary().getVisualBounds();
        primaryStage.setScene(new Scene(root,
                Math.min(WINDOW_WIDTH, screen.getWidth() * 0.9), Math.min(WINDOW_HEIGHT, screen.getHeight() * 0.85)));
        AppIcons.apply(primaryStage);
        primaryStage.titleProperty().bind(this.sounds.nameProperty()
                .map(name -> Messages.format("application.windowTitle", name, Messages.format("application.title"))));
        primaryStage.setOnCloseRequest(event -> {
            if (!viewModel.confirmExit()) {
                event.consume();
            }
        });
        primaryStage.setMinWidth(MIN_WINDOW_WIDTH);
        primaryStage.setMinHeight(MIN_WINDOW_HEIGHT);
        settings.window().filter(Vco2App::isReachable).ifPresent(this::restoreWindow);
        primaryStage.show();
        trackWindow();
        startAudio();
    }

    /// Without an audio output, the instrument can be operated but not heard.
    private void startAudio() {
        try {
            this.output = Optional.of(AudioOutput.open(this.engine));
        } catch (final IllegalStateException e) {
            System.getLogger(Vco2App.class.getName()).log(System.Logger.Level.WARNING, e.getMessage(), e);
            final var alert = new Alert(Alert.AlertType.WARNING, Messages.format("audio.unavailable"));
            alert.initOwner(this.stage);
            alert.setHeaderText(null);
            alert.show();
        }
    }

    @Override
    public void stop() {
        this.output.ifPresent(AudioOutput::close);
        if (this.stage != null) {
            final var state = Optional.ofNullable(this.window).map(normal -> new WindowState(normal.x(), normal.y(),
                    normal.width(), normal.height(), this.stage.isMaximized()));
            this.store.save(new Settings(state, List.copyOf(this.sounds.getRecentFiles())));
        }
    }

    private static boolean isReachable(final WindowState state) {
        return !Screen.getScreensForRectangle(state.x() + state.width() / 2 - MIN_VISIBLE_SIZE / 2, state.y(),
                MIN_VISIBLE_SIZE, 1).isEmpty();
    }

    private void restoreWindow(final WindowState state) {
        this.stage.setX(state.x());
        this.stage.setY(state.y());
        this.stage.setWidth(state.width());
        this.stage.setHeight(state.height());
        this.window = state;
        this.stage.setMaximized(state.maximized());
    }

    private void trackWindow() {
        // When the window is maximized, its position changes first: look at it when all events have arrived.
        this.stage.xProperty().subscribe(_ -> Platform.runLater(this::recordWindow));
        this.stage.yProperty().subscribe(_ -> Platform.runLater(this::recordWindow));
        this.stage.widthProperty().subscribe(_ -> Platform.runLater(this::recordWindow));
        this.stage.heightProperty().subscribe(_ -> Platform.runLater(this::recordWindow));
    }

    private void recordWindow() {
        // position and size of a maximized, minimized or full screen window are not those to restore
        if (!this.stage.isMaximized() && !this.stage.isIconified() && !this.stage.isFullScreen()) {
            this.window = new WindowState(this.stage.getX(), this.stage.getY(), this.stage.getWidth(),
                    this.stage.getHeight(), false);
        }
    }
}
