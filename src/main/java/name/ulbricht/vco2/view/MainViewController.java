package name.ulbricht.vco2.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Marks;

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

    private final MainViewModel viewModel;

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
        WindowFocus.onLost(this.rootPane, () -> {
            this.keyboardPane.keys().releaseAll();
            this.viewModel.releaseAll();
        });
    }

    /// Opens the tab that a step of the introduction needs.
    private void showTab(final LessonStep step) {
        showTab(step.marks(), step.isSequenced());
    }

    /// Opens the tab with the controls of a point, or else the one that plays the sound.
    private void showTab(final Point point) {
        showTab(point.marks(), point.sound().play() == Sound.Play.SEQUENCER);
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
    private void handleExit() {
        if (this.viewModel.sounds().confirmClose()) {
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
    private void handlePrevious() {
        this.viewModel.sounds().previous();
    }

    @FXML
    private void handleNext() {
        this.viewModel.sounds().next();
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
