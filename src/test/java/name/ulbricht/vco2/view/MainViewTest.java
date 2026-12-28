package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javafx.css.PseudoClass;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.library.Sound;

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
        Fx.write(Fx.call(() -> open().snapshot(null)), Path.of(System.getProperty("screenshot")));
    }

    private static Scene open() throws Exception {
        final var scene = new Scene(MainView.load(new Engine()).<Parent>getRoot(), WIDTH, HEIGHT);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return scene;
    }
}
