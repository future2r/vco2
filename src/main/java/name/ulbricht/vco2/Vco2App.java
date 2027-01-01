package name.ulbricht.vco2;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.application.Preloader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.vco2.engine.AudioOutput;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.WarmUp;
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

    /// How many pictures have to be drawn until the splash screen is surely visible.
    private static final int SPLASH_FRAMES = 3;

    private final Engine engine = new Engine();

    /// Completes when the code that renders the sound is fast enough.
    private CompletableFuture<Void> warmUp;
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

    /// Lets the splash screen appear, because building the window keeps the JavaFX thread busy.
    @Override
    public void init() {
        this.warmUp = CompletableFuture.runAsync(WarmUp::run);
        final var visible = new CompletableFuture<Void>();
        Platform.runLater(() -> new AnimationTimer() {

            private int frames;

            @Override
            public void handle(final long now) {
                this.frames++;
                if (this.frames == SPLASH_FRAMES) {
                    stop();
                    visible.complete(null);
                }
            }
        }.start());
        visible.completeOnTimeout(null, 1, TimeUnit.SECONDS).join();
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
        this.warmUp.whenComplete((_, failure) -> {
            if (failure != null) {
                // the sound may only stutter at first
                log(System.Logger.Level.WARNING, "The warm-up failed", failure);
            }
            Platform.runLater(this::showOrExit);
        });
    }

    /// Ends the application if its window cannot be shown; otherwise, the splash screen would stay forever.
    private void showOrExit() {
        try {
            show();
        } catch (final RuntimeException | Error e) {
            log(System.Logger.Level.ERROR, "The window cannot be shown", e);
            Platform.exit();
        }
    }

    private static void log(final System.Logger.Level level, final String message, final Throwable failure) {
        System.getLogger(Vco2App.class.getName()).log(level, message, failure);
    }

    /// Shows the window in place of the splash screen.
    private void show() {
        this.stage.show();
        notifyPreloader(new Preloader.ProgressNotification(1));
        trackWindow();
        startAudio();
    }

    /// Without an audio output, the instrument can be operated but not heard.
    private void startAudio() {
        try {
            this.output = Optional.of(AudioOutput.open(this.engine));
        } catch (final IllegalStateException e) {
            log(System.Logger.Level.WARNING, e.getMessage(), e);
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
