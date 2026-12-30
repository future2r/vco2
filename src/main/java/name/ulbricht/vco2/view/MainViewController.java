package name.ulbricht.vco2.view;

import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javafx.animation.AnimationTimer;
import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Piece;

/// Connects the main view with its view model.
public final class MainViewController {

    @FXML
    private Parent rootPane;
    @FXML
    private Menu recentMenu;
    @FXML
    private CheckMenuItem explanationItem;
    @FXML
    private CheckMenuItem fullScreenItem;
    @FXML
    private ToggleButton libraryButton;
    @FXML
    private Label soundLabel;
    @FXML
    private Label statusLabel;
    @FXML
    private ScopeView scopeView;
    @FXML
    private CheckMenuItem runItem;
    @FXML
    private CheckMenuItem recordItem;
    @FXML
    private Menu deviceMenu;
    @FXML
    private HBox topBar;
    @FXML
    private VBox topBox;
    @FXML
    private MenuButton menuButton;
    @FXML
    private MenuItem libraryItem;
    @FXML
    private MenuItem saveAsItem;
    @FXML
    private Button saveAsButton;
    @FXML
    private Button unplugAllButton;
    @FXML
    private ToggleButton startButton;
    @FXML
    private Knob tempoKnob;
    @FXML
    private Label tempoLabel;
    @FXML
    private ToggleButton recordButton;
    @FXML
    private HBox deviceBar;
    @FXML
    private RhythmPane rhythmPane;
    @FXML
    private PanelView panelView;
    @FXML
    private TabPane drawer;
    @FXML
    private Tab keyboardTab;
    @FXML
    private Tab sequencerTab;
    @FXML
    private Tab effectsTab;
    @FXML
    private KeyboardPane keyboardPane;
    @FXML
    private SequencerPane sequencerPane;
    @FXML
    private EffectsPane effectsPane;
    @FXML
    private LibraryPane libraryPane;
    @FXML
    private LessonPane lessonPane;
    @FXML
    private ToggleButton explanationButton;
    @FXML
    private ExplanationPane explanationPane;

    @FXML
    private CheckMenuItem landscapeItem;

    /// Below this width, the bar with the devices leaves out what is not necessary.
    private static final double NARROW = 1200;

    private static final boolean MAC = System.getProperty("os.name", "").startsWith("Mac");

    private final MainViewModel viewModel;

    /// The window with the landscape, once it was opened.
    private Optional<LandscapeWindow> landscape = Optional.empty();

    /// Whether the key of the landscape is held. It would open and close the window with every repetition.
    private boolean landscapeKeyDown;

    private final AnimationTimer clock = new AnimationTimer() {
        @Override
        public void handle(final long now) {
            showRecordingTime();
        }
    };

    /// Creates the controller.
    ///
    /// @param engine plays the sound
    MainViewController(final Engine engine) {
        this.viewModel = new MainViewModel(engine, new FxDialogs(() -> this.rootPane.getScene().getWindow()));
    }

    /// {@return the state of the window}
    public MainViewModel getViewModel() {
        return this.viewModel;
    }

    @FXML
    private void initialize() {
        this.panelView.connect(this.viewModel);
        this.keyboardPane.connect(this.viewModel);
        this.sequencerPane.connect(this.viewModel);
        this.effectsPane.connect(this.viewModel);
        connectBars();
        connectDeviceMenu();
        this.lessonPane.connect(this.viewModel.lessons());
        this.viewModel.lessons().stepProperty().subscribe(step -> step.ifPresent(this::showTab));
        final var explanation = this.viewModel.explanation();
        this.explanationPane.connect(explanation);
        this.explanationButton.disableProperty().bind(explanation.availableProperty().not());
        this.explanationItem.disableProperty().bind(this.explanationButton.disableProperty());
        explanation.pointProperty().subscribe(point -> {
            this.explanationButton.setSelected(point.isPresent());
            this.explanationItem.setSelected(point.isPresent());
            point.ifPresent(this::showTab);
        });
        this.scopeView.setBuffer(this.viewModel.scope());
        this.statusLabel.textProperty().bind(this.viewModel.statusProperty());
        this.soundLabel.textProperty().bind(this.viewModel.sounds().nameProperty());
        this.viewModel.sounds().getRecentFiles().subscribe(this::showRecentFiles);
        showRecentFiles();

        this.libraryPane.visibleProperty().bind(this.libraryButton.selectedProperty());
        this.viewModel.sounds().librarySoundProperty().subscribe(this.libraryPane::setCurrent);
        this.libraryPane.setOnChoose(sound -> {
            if (this.viewModel.sounds().load(sound)) {
                this.libraryButton.setSelected(false);
            }
        });

        final var keys = new ComputerKeys(this.keyboardPane.keys());
        // before the focused control, which would search for a mnemonic
        this.rootPane.addEventFilter(KeyEvent.ANY, keys::handle);
        this.rootPane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && this.libraryButton.isSelected()) {
                this.libraryButton.setSelected(false);
                event.consume();
            }
        });
        FullScreen.connect(this.rootPane, this.fullScreenItem);
        WindowFocus.onLost(this.rootPane, this::releaseKeys);
        // needs a graphics card
        this.landscapeItem.setDisable(!Platform.isSupported(ConditionalFeature.SCENE3D));
        this.rootPane.addEventFilter(KeyEvent.ANY, this::ignoreRepetition);
    }

    /// Lets the key of the landscape work once until it is released. The landscape passes its keys on to here.
    private void ignoreRepetition(final KeyEvent event) {
        if (event.getCode() == KeyCode.F6) {
            if (event.getEventType() == KeyEvent.KEY_PRESSED && this.landscapeKeyDown) {
                event.consume();
            }
            this.landscapeKeyDown = event.getEventType() == KeyEvent.KEY_PRESSED;
        }
    }

    /// Takes the focus from the landscape, for what is operated with the keys here.
    private void takeFocus() {
        Optional.ofNullable(this.rootPane.getScene().getWindow()).ifPresent(Window::requestFocus);
    }

    private void releaseKeys() {
        this.keyboardPane.keys().releaseAll();
        this.viewModel.keys().releaseAll();
        // the focus may just move between the two windows; in another program, the release would be missed
        Platform.runLater(() -> {
            if (Window.getWindows().stream().noneMatch(Window::isFocused)) {
                this.landscapeKeyDown = false;
            }
        });
    }

    private void connectBars() {
        final var narrow = this.deviceBar.widthProperty().lessThan(NARROW);
        devicePanes().forEach(pane -> pane.connect(this.viewModel, narrow));
        this.viewModel.deviceProperty().subscribe((before, chosen) -> {
            this.rootPane.getStyleClass().remove(DevicePane.styleClass(before.intValue()));
            this.rootPane.getStyleClass().add(DevicePane.styleClass(chosen.intValue()));
        });
        this.rootPane.getStyleClass().add(DevicePane.styleClass(this.viewModel.getDevice()));
        this.rhythmPane.connect(this.viewModel, narrow);
        PanelControls.connect(this.topBar, this.viewModel);
        this.viewModel.marksProperty().subscribe(marks -> Hint.show(this.topBar, marks));
        this.tempoLabel.textProperty().bind(this.tempoKnob.valueProperty()
                .map(position -> ControlTexts.value(Control.TEMPO, position.doubleValue())));
        connectMenu();
        describe(this.menuButton, "action.menu", Optional.empty());
        describe(this.libraryButton, "action.library", Optional.of(this.libraryItem));
        describe(this.explanationButton, "action.explanation", Optional.empty());
        describe(this.saveAsButton, "action.saveAs", Optional.of(this.saveAsItem));
        describe(this.unplugAllButton, "action.unplugAll", Optional.empty());

        this.startButton.selectedProperty().bindBidirectional(this.viewModel.runningProperty());
        this.runItem.selectedProperty().bindBidirectional(this.viewModel.runningProperty());
        this.viewModel.runningProperty().subscribe(running ->
                describe(this.startButton, running ? "action.stop" : "action.start", Optional.of(this.runItem),
                        "help.run"));
        this.viewModel.lessons().stepProperty().subscribe(step -> {
            Hint.mark(this.startButton, step, Place.START);
            Hint.mark(this.recordButton, step, Place.RECORD);
        });

        this.viewModel.recording().activeProperty().subscribe(active -> {
            this.recordButton.setSelected(active);
            this.recordItem.setSelected(active);
            describe(this.recordButton, active ? "action.stop" : "action.record", Optional.of(this.recordItem),
                    "help.record");
            showRecordingTime();
            if (active) {
                this.clock.start();
            } else {
                this.clock.stop();
            }
        });
    }

    private void connectMenu() {
        if (MAC) {
            useMenuBar();
        }
        this.rootPane.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.F10 && this.menuButton.isVisible()) {
                takeFocus();
                this.menuButton.show();
                event.consume();
            }
        });
    }

    /// Moves the menus from the button to a menu bar, which macOS shows at the top of the screen.
    void useMenuBar() {
        final var menus = this.menuButton.getItems().stream().map(Menu.class::cast).toList();
        this.menuButton.getItems().clear();
        this.menuButton.setVisible(false);
        this.menuButton.setManaged(false);
        final var bar = new MenuBar(menus.toArray(Menu[]::new));
        bar.setUseSystemMenuBar(true);
        this.topBox.getChildren().addFirst(bar);
    }

    /// Tells what a button with an icon does: its name with the key of the menu item, and some help.
    private static void describe(final ButtonBase button, final String name, final Optional<MenuItem> item,
            final String... help) {
        button.setAccessibleText(Messages.format(name));
        final var key = item.map(MenuItem::getAccelerator).map(keys -> " (" + keys.getDisplayText() + ")");
        final var tooltip = new HelpTooltip();
        tooltip.setText(Stream.concat(Stream.of(Messages.format(name) + key.orElse("")),
                Stream.of(help).map(Messages::format)).collect(Collectors.joining("\n")));
        button.setTooltip(tooltip);
    }

    private Stream<DevicePane> devicePanes() {
        return this.deviceBar.getChildren().stream().filter(DevicePane.class::isInstance).map(DevicePane.class::cast);
    }

    private void showRecordingTime() {
        final var recording = this.viewModel.recording();
        final var seconds = (int) recording.seconds();
        this.recordButton.setText(recording.activeProperty().get()
                ? Messages.format("action.recording", seconds / 60, seconds % 60) : "");
    }

    private void connectDeviceMenu() {
        final var group = new ToggleGroup();
        final var items = IntStream.range(0, Piece.DEVICES).mapToObj(number -> {
            final var item = new RadioMenuItem();
            // the name may contain an underscore
            item.setMnemonicParsing(false);
            item.setToggleGroup(group);
            item.setAccelerator(KeyCombination.valueOf("Shortcut+" + (number + 1)));
            item.setOnAction(_ -> this.viewModel.chooseDevice(number));
            item.textProperty().bind(this.viewModel.pieceProperty()
                    .map(piece -> Messages.format("status.device", number + 1, piece.device(number).name())));
            return item;
        }).toList();
        this.deviceMenu.getItems().addAll(0, items);
        this.viewModel.deviceProperty().subscribe(chosen -> items.get(chosen.intValue()).setSelected(true));
    }

    /// Opens the tab that a step of the introduction needs.
    private void showTab(final LessonStep step) {
        showTab(step.marks(step.device()), step.isSequenced());
    }

    /// Opens the tab with the controls of a point, or else the one that plays the sound.
    private void showTab(final Point point) {
        showTab(point.marks(), this.viewModel.getPatch().get(Control.DEVICE_SEQUENCED) > 0.5);
    }

    private void showTab(final Marks marks, final boolean sequenced) {
        final Tab tab;
        if (Hint.concerns(this.effectsPane, marks)) {
            tab = this.effectsTab;
        } else {
            tab = sequenced ? this.sequencerTab : this.keyboardTab;
        }
        this.drawer.getSelectionModel().select(tab);
    }

    private void showRecentFiles() {
        final var files = this.viewModel.sounds().getRecentFiles();
        this.recentMenu.getItems().setAll(files.stream().map(file -> {
            final var item = new MenuItem(file.toString());
            // an underscore in a file name is no mnemonic
            item.setMnemonicParsing(false);
            item.setOnAction(_ -> this.viewModel.sounds().openRecent(file));
            return item;
        }).toList());
        this.recentMenu.setDisable(files.isEmpty());
    }

    @FXML
    private void handleOpen() {
        this.viewModel.sounds().open();
    }

    @FXML
    private void handleSave() {
        this.viewModel.sounds().save();
    }

    @FXML
    private void handleSaveAs() {
        this.viewModel.sounds().saveAs();
    }

    @FXML
    private void handleSaveDevice() {
        this.viewModel.sounds().saveDevice();
    }

    @FXML
    private void handleRename() {
        takeFocus();
        devicePanes().filter(pane -> pane.getDevice() == this.viewModel.getDevice()).forEach(DevicePane::rename);
    }

    @FXML
    private void handleRecord() {
        final var recording = this.viewModel.recording();
        if (recording.activeProperty().get()) {
            recording.stop();
        } else {
            recording.start();
        }
        // a recording that could not be started
        this.recordButton.setSelected(recording.activeProperty().get());
        this.recordItem.setSelected(recording.activeProperty().get());
    }

    @FXML
    private void handleExit() {
        if (this.viewModel.confirmExit()) {
            Platform.exit();
        }
    }

    @FXML
    private void handleLibrary() {
        this.libraryButton.setSelected(!this.libraryButton.isSelected());
    }

    @FXML
    private void handleExplanation() {
        final var explanation = this.viewModel.explanation();
        if (explanation.pointProperty().get().isPresent()) {
            explanation.close();
        } else {
            explanation.open();
        }
    }

    @FXML
    private void handleLandscape() {
        if (this.landscape.isEmpty()) {
            final var window = new LandscapeWindow(this.viewModel, this.rootPane, this::releaseKeys);
            window.showingProperty().subscribe((_, showing) -> this.landscapeItem.setSelected(showing));
            this.landscape = Optional.of(window);
        }
        this.landscape.get().show(this.landscapeItem.isSelected());
    }

    @FXML
    private void handleUnplugAll() {
        this.viewModel.unplugAll();
    }

    @FXML
    private void handleReset() {
        this.viewModel.sounds().reset();
    }

    @FXML
    private void handleIntroduction() {
        this.viewModel.lessons().open();
    }

    @FXML
    private void handleAbout() {
        final var dialog = new Dialog<Void>();
        dialog.initOwner(this.rootPane.getScene().getWindow());
        dialog.setTitle(Messages.format("about.title"));
        dialog.setDialogPane(new AboutPane(AboutInfo.ofRuntime()));
        dialog.showAndWait();
    }
}
