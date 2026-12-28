package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import javafx.scene.Parent;
import javafx.scene.Scene;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.vco2.engine.Engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

    /// Renders the picture of the README: `mvnw test -Dtest=MainViewTest -Dscreenshot=docs/screenshot.png`.
    @Test
    @EnabledIfSystemProperty(named = "screenshot", matches = ".+")
    void renderReadmePicture() throws Exception {
        Fx.write(Fx.call(() -> open().snapshot(null)), Path.of(System.getProperty("screenshot")));
    }

    private static Scene open() throws Exception {
        final var scene = new Scene(MainView.load(new MainViewModel(new Engine())).<Parent>getRoot(), WIDTH, HEIGHT);
        scene.getRoot().applyCss();
        scene.getRoot().layout();
        return scene;
    }
}
