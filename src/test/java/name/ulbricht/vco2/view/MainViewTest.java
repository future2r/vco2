package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuBar;
import javafx.scene.control.TabPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Operates the content of the main window.
class MainViewTest {

    private static final int WIDTH = 1500;
    private static final int HEIGHT = 1020;

    private static Locale defaultLocale;

    @BeforeAll
    static void useEnglish() {
        defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
    }

    @AfterAll
    static void restoreLocale() {
        Locale.setDefault(defaultLocale);
    }

    @Test
    void theLogoIsVisible() throws Exception {
        final var bounds = Fx.call(() -> {
            final var scene = open();
            return scene.getRoot().lookup(".logo").getLayoutBounds();
        });
        // 4 shapes and the circle, 262 + 203 units wide
        assertEquals(480, bounds.getWidth(), 15);
    }

    @Test
    void theAboutDialogBringsItsStylesheet() throws Exception {
        assertEquals(List.of(MainView.getStylesheet()),
                Fx.call(() -> List.copyOf(new AboutPane(AboutInfo.ofRuntime()).getStylesheets())));
    }

    @Test
    void aSoundIsChosenInTheLibrary() throws Exception {
        Fx.call(() -> {
            final var scene = open();
            final var library = scene.getRoot().lookup(".library");
            final var button = (ToggleButton) scene.getRoot().lookup(".toggle-button");
            assertFalse(library.isVisible());
            button.fire();
            assertTrue(library.isVisible());
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            write(scene, "library");
            final var entries = library.lookupAll(".sound");
            // each entry is only as tall as its three lines
            entries.forEach(entry -> assertEquals(70, entry.getLayoutBounds().getHeight(), 20));
            assertEquals(Sound.values().length, entries.size());
            entries.stream().map(Button.class::cast)
                    .filter(entry -> entry.getAccessibleText().equals(Sound.BASIC.title())).forEach(Button::fire);
            assertFalse(library.isVisible());
            assertEquals(Sound.BASIC.title(), ((Label) scene.getRoot().lookup(".sound-name")).getText());

            button.fire();
            Event.fireEvent(button, key(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE));
            assertFalse(library.isVisible());
            return null;
        });
    }

    /// The letters play wherever the focus is.
    @Test
    void aLetterHoldsAKey() throws Exception {
        Fx.call(() -> {
            final var scene = open();
            final var button = scene.getRoot().lookup(".toggle-button");
            final var held = PseudoClass.getPseudoClass("held");
            Event.fireEvent(button, key(KeyEvent.KEY_PRESSED, KeyCode.A));
            assertEquals(1, scene.getRoot().lookupAll(".white-key").stream()
                    .filter(node -> node.getPseudoClassStates().contains(held)).count());
            Event.fireEvent(button, key(KeyEvent.KEY_RELEASED, KeyCode.A));
            assertEquals(0, scene.getRoot().lookupAll(".white-key").stream()
                    .filter(node -> node.getPseudoClassStates().contains(held)).count());
            return null;
        });
    }

    /// The units below the panel have the controls that are not on it.
    @Test
    void everyOtherControlIsBelowThePanel() throws Exception {
        Fx.call(() -> {
            final var scene = open();
            final var tabs = (TabPane) scene.getRoot().lookup(".drawer");
            final var controls = tabs.getTabs().stream()
                    .flatMap(tab -> ((Parent) tab.getContent()).getChildrenUnmodifiable().stream())
                    .filter(PanelControl.class::isInstance).map(child -> ((PanelControl) child).getControl()).toList();
            assertEquals(EnumSet.range(Control.KEYBOARD_INTERVAL, Control.GATE_16), Set.copyOf(controls));
            assertEquals(controls.size(), Set.copyOf(controls).size(), "a control exists twice");
            for (final var tab : tabs.getTabs()) {
                tabs.getSelectionModel().select(tab);
                scene.getRoot().applyCss();
                scene.getRoot().layout();
                write(scene, "tab" + tabs.getTabs().indexOf(tab));
            }
            return null;
        });
    }

    @Test
    void theLampsFollowTheSequencer() throws Exception {
        Fx.call(() -> {
            final var engine = new Engine();
            final var viewModel = new MainViewModel(engine, new TestDialogs());
            final var pane = new SequencerPane();
            pane.connect(viewModel);
            final var start = (ToggleButton) pane.lookup(".toggle-button");
            final var lit = PseudoClass.getPseudoClass("lit");
            start.fire();
            engine.render(new float[Engine.BLOCK], new float[Engine.BLOCK]);
            pane.showStep();
            final var lamps = pane.getChildren().stream().filter(Circle.class::isInstance).toList();
            assertEquals(Engine.STEPS, lamps.size());
            assertTrue(lamps.getFirst().getPseudoClassStates().contains(lit));
            start.fire();
            engine.render(new float[Engine.BLOCK], new float[Engine.BLOCK]);
            pane.showStep();
            assertFalse(lamps.getFirst().getPseudoClassStates().contains(lit));

            final var labels = pane.getChildren().stream().filter(Label.class::isInstance).map(Label.class::cast)
                    .map(Label::getText).toList();
            assertEquals(List.of("124 BPM", "C2", "C3", "G2", "C3", "D♯2"), labels.subList(0, 6));
            viewModel.clearSequence();
            assertEquals(0, viewModel.getPatch().get(Control.GATE_1));
            assertEquals(0, viewModel.getPatch().get(Control.STEP_16));
            return null;
        });
    }

    @Test
    void theFullScreenIsSwitchedWithTheKeyboard() throws Exception {
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(open());
            newStage.show();
            return newStage;
        });
        try {
            // a held key repeats its event
            press(stage, KeyCode.F11, KeyCode.F11);
            assertFullScreen(true, stage);
            release(stage, KeyCode.F11);
            press(stage, KeyCode.F11);
            assertFullScreen(false, stage);
            release(stage, KeyCode.F11);

            press(stage, KeyCode.F11);
            Fx.run(() -> ((ToggleButton) stage.getScene().getRoot().lookup(".toggle-button")).fire());
            press(stage, KeyCode.ESCAPE);
            assertFalse(Fx.call(() -> stage.getScene().getRoot().lookup(".library").isVisible()));
            assertFullScreen(true, stage);
            press(stage, KeyCode.ESCAPE);
            assertFullScreen(false, stage);
        } finally {
            Fx.run(stage::hide);
        }
    }

    private static void press(final Stage stage, final KeyCode... codes) throws Exception {
        for (final var code : codes) {
            Fx.run(() -> Event.fireEvent(stage.getScene().getRoot(), key(KeyEvent.KEY_PRESSED, code)));
        }
    }

    private static void release(final Stage stage, final KeyCode code) throws Exception {
        Fx.run(() -> Event.fireEvent(stage.getScene().getRoot(), key(KeyEvent.KEY_RELEASED, code)));
    }

    /// The window and the menu item agree.
    private static void assertFullScreen(final boolean expected, final Stage stage) throws Exception {
        Fx.run(() -> {
            final var item = ((MenuBar) stage.getScene().getRoot().lookup(".menu-bar")).getMenus().stream()
                    .flatMap(menu -> menu.getItems().stream()).filter(CheckMenuItem.class::isInstance)
                    .map(CheckMenuItem.class::cast).findFirst().orElseThrow();
            assertEquals(expected, stage.isFullScreen());
            assertEquals(expected, item.isSelected());
        });
    }

    private static KeyEvent key(final EventType<KeyEvent> type, final KeyCode code) {
        return new KeyEvent(type, "", "", code, false, false, false, false);
    }

    /// Writes a picture of a part of the window to look at: `mvnw test -Dtest=MainViewTest -Dpictures=target`.
    private static void write(final Scene scene, final String name) throws Exception {
        final var folder = System.getProperty("pictures");
        if (folder != null) {
            Fx.write(scene.snapshot(null), Path.of(folder, name + ".png"));
        }
    }

    /// Renders the picture of the README: `mvnw test -Dtest=MainViewTest -Dscreenshot=docs/screenshot.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot", matches = ".+")
    void renderReadmePicture() throws Exception {
        Fx.write(Fx.call(() -> {
            final var engine = new Engine();
            final var loader = MainView.load(engine);
            final var scene = show(loader.getRoot());
            loader.<MainViewController>getController().getViewModel().sounds().load(Sound.SPACE_SIGNALS);
            for (var block = 0; block < 300; block++) {
                engine.render(new float[Engine.BLOCK], new float[Engine.BLOCK]);
            }
            ((ScopeView) scene.getRoot().lookup(".scope")).draw();
            return scene.snapshot(null);
        }), Path.of(System.getProperty("screenshot")));
    }

    private static Scene open() throws Exception {
        return show(MainView.load(new Engine()).getRoot());
    }

    private static Scene show(final Parent root) {
        final var scene = new Scene(root, WIDTH, HEIGHT);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return scene;
    }
}
