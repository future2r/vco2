package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.List;

import javafx.application.ConditionalFeature;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SubScene;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.shape.TriangleMesh;
import javafx.stage.Stage;
import javafx.stage.Window;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.Player;
import name.ulbricht.vco2.library.Sound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Operates the landscape. The headless platform cannot draw it, but it knows its points and labels.
class LandscapePaneTest {

    private static final double PICTURE = 1.0 / 60;

    private static LandscapePane open(final Engine engine) {
        final var pane = new LandscapePane(engine.scope());
        final var scene = new Scene(pane, 1000, 600);
        scene.getStylesheets().add(MainView.getStylesheet());
        pane.applyCss();
        pane.layout();
        return pane;
    }

    private static void play(final Player player, final LandscapePane pane, final double seconds) {
        for (var picture = 0; picture < seconds / PICTURE; picture++) {
            player.play(PICTURE);
            pane.advance(PICTURE);
        }
    }

    private static List<LandscapeStrip> strips(final LandscapePane pane) {
        return ((SubScene) pane.getChildren().getFirst()).getRoot().getChildrenUnmodifiable().stream()
                .filter(LandscapeStrip.class::isInstance)
                .map(LandscapeStrip.class::cast).filter(LandscapeStrip::isVisible)
                .sorted((one, other) -> Double.compare(one.getTranslateZ(), other.getTranslateZ())).toList();
    }

    /// Returns a coordinate of a point in the landscape.
    private static double coordinate(final LandscapeStrip strip, final int row, final int band, final int axis) {
        final var value = ((TriangleMesh) strip.getMesh()).getPoints().get(3 * (row * Landscape.BANDS + band) + axis);
        return axis == 2 ? value + strip.getTranslateZ() : value;
    }

    /// There is no gap between the strips, and together they reach from the front to the back.
    @Test
    void theStripsMakeOneLandscape() throws Exception {
        Fx.run(() -> {
            final var player = Player.start(Sound.CHASE.piece());
            final var pane = open(player.engine());
            play(player, pane, 9.13);
            final var strips = strips(pane);
            for (var index = 1; index < strips.size(); index++) {
                for (var band = 0; band < Landscape.BANDS; band++) {
                    for (var axis = 0; axis < 3; axis++) {
                        assertEquals(coordinate(strips.get(index - 1), 0, band, axis),
                                coordinate(strips.get(index), LandscapeStrip.STEP, band, axis), 0.01);
                    }
                }
            }
            assertEquals(0, coordinate(strips.getFirst(), LandscapeStrip.STEP, 0, 2), 0.01);
            assertEquals(LandscapeStrip.DEPTH, coordinate(strips.getLast(), 0, 0, 2), 0.01);
            assertTrue(strips.stream().anyMatch(strip -> coordinate(strip, 0, 40, 1) < -50));
        });
    }

    private static Point2D place(final LandscapePane pane, final String text) {
        return pane.lookupAll(".landscape-label").stream().map(Label.class::cast)
                .filter(label -> label.getText().equals(text)).findFirst()
                .map(label -> new Point2D(label.getLayoutX(), label.getLayoutY())).orElseThrow();
    }

    private static MouseEvent mouse(final EventType<MouseEvent> type, final double x, final double y,
            final int clicks) {
        return new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, clicks, false, false, false, false,
                type != MouseEvent.MOUSE_CLICKED, false, false, false, false, true, null);
    }

    private static void drag(final LandscapePane pane, final double x, final double y) {
        Event.fireEvent(pane, mouse(MouseEvent.MOUSE_PRESSED, 500, 300, 1));
        Event.fireEvent(pane, mouse(MouseEvent.MOUSE_DRAGGED, 500 + x, 300 + y, 1));
        pane.layout();
    }

    @Test
    void theMouseTurnsAndADoubleClickTurnsBack() throws Exception {
        Fx.run(() -> {
            final var pane = open(new Engine());
            final var low = ControlTexts.frequency(50);
            final var high = ControlTexts.frequency(5000);
            final var before = place(pane, low);
            assertTrue(before.getX() < place(pane, high).getX());

            // from behind, the high frequencies are on the left
            drag(pane, 600, 0);
            assertTrue(place(pane, low).getX() > place(pane, high).getX());
            Event.fireEvent(pane, mouse(MouseEvent.MOUSE_CLICKED, 500, 300, 2));
            pane.layout();
            assertEquals(before, place(pane, low));

            // from above, but not from below
            drag(pane, 0, -5000);
            assertTrue(place(pane, Messages.format("landscape.ago", 6)).getY() < place(pane, low).getY());
            Event.fireEvent(pane, mouse(MouseEvent.MOUSE_CLICKED, 500, 300, 2));

            Event.fireEvent(pane, new ScrollEvent(ScrollEvent.SCROLL, 500, 300, 500, 300, false, false, false, false,
                    false, false, 0, 200, 0, 200, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                    ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null));
            pane.layout();
            assertTrue(place(pane, high).getX() - place(pane, low).getX() > 1.2 * 500);
        });
    }

    private static KeyEvent key(final EventType<KeyEvent> type, final KeyCode code) {
        return new KeyEvent(type, "", "", code, false, false, false, false);
    }

    /// The keys of the computer play in both windows.
    @Test
    void theWindowPassesTheKeysOn() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var controller = loader.<MainViewController>getController();
            final var stage = new Stage();
            stage.setScene(new Scene(loader.getRoot(), 1500, 1000));
            stage.show();
            final var window = new LandscapeWindow(controller.getViewModel(), loader.getRoot(), () -> {
            });
            window.show(true);
            assertTrue(window.showingProperty().get());
            final var opened = landscapeOf(stage);
            assertTrue(opened.getTitle().contains(controller.getViewModel().sounds().nameProperty().get()));

            final var keyboard = (KeyboardView) loader.<Parent>getRoot().lookup(".keyboard");
            final var pane = opened.getScene().getRoot();
            Event.fireEvent(pane, key(KeyEvent.KEY_PRESSED, KeyCode.A));
            assertTrue(keyboard.isHeldBy(KeyCode.A));
            Event.fireEvent(pane, key(KeyEvent.KEY_RELEASED, KeyCode.A));
            assertFalse(keyboard.isHeldBy(KeyCode.A));
            Event.fireEvent(pane, key(KeyEvent.KEY_PRESSED, KeyCode.F5));
            assertTrue(controller.getViewModel().runningProperty().get());

            Event.fireEvent(pane, key(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE));
            assertFalse(window.showingProperty().get());
            stage.close();
            return null;
        });
    }

    private static CheckMenuItem item(final Parent root) {
        return ((MenuButton) root.lookup(".main-menu")).getItems().stream().map(Menu.class::cast)
                .flatMap(menu -> menu.getItems().stream()).filter(CheckMenuItem.class::isInstance)
                .map(CheckMenuItem.class::cast)
                .filter(entry -> entry.getText().equals(Messages.format("menu.view.landscape"))).findFirst()
                .orElseThrow();
    }

    /// Returns the landscape in front of a window.
    private static Stage landscapeOf(final Stage stage) {
        return Window.getWindows().stream().filter(Stage.class::isInstance).map(Stage.class::cast)
                .filter(other -> other.getOwner() == stage).findFirst().orElseThrow();
    }

    /// Holding the key repeats it, in whichever window has the focus.
    @Test
    void theKeyOpensAndClosesTheWindowOnce() throws Exception {
        Fx.call(() -> {
            final var root = MainView.load(new Engine()).<Parent>getRoot();
            final var stage = new Stage();
            stage.setScene(new Scene(root, 1500, 1000));
            stage.show();
            final var item = item(root);
            item.setDisable(false);
            Event.fireEvent(root, key(KeyEvent.KEY_PRESSED, KeyCode.F6));
            assertTrue(item.isSelected());
            final var pane = landscapeOf(stage).getScene().getRoot();
            Event.fireEvent(pane, key(KeyEvent.KEY_PRESSED, KeyCode.F6));
            Event.fireEvent(root, key(KeyEvent.KEY_PRESSED, KeyCode.F6));
            assertTrue(landscapeOf(stage).isShowing());
            Event.fireEvent(pane, key(KeyEvent.KEY_RELEASED, KeyCode.F6));
            Event.fireEvent(pane, key(KeyEvent.KEY_PRESSED, KeyCode.F6));
            assertFalse(item.isSelected());
            assertFalse(pane.getScene().getWindow().isShowing());
            stage.close();
            return null;
        });
    }

    /// The new name is typed in the main window.
    @Test
    void renamingTakesTheFocusFromTheLandscape() throws Exception {
        final var stage = Fx.call(() -> {
            final var root = MainView.load(new Engine()).<Parent>getRoot();
            final var main = new Stage();
            main.setScene(new Scene(root, 1500, 1000));
            main.show();
            item(root).setDisable(false);
            Event.fireEvent(root, key(KeyEvent.KEY_PRESSED, KeyCode.F6));
            landscapeOf(main).requestFocus();
            return main;
        });
        Fx.run(() -> {
            assertTrue(landscapeOf(stage).isFocused());
            Event.fireEvent(landscapeOf(stage).getScene().getRoot(), key(KeyEvent.KEY_PRESSED, KeyCode.F2));
        });
        Fx.run(() -> {
            assertTrue(stage.isFocused());
            assertTrue(stage.getScene().getFocusOwner() instanceof TextField);
            stage.close();
        });
    }

    @Test
    void theMenuItemNeedsAGraphicsCard() throws Exception {
        final var item = Fx.call(() -> item(MainView.load(new Engine()).getRoot()));
        assertEquals(Platform.isSupported(ConditionalFeature.SCENE3D), !item.isDisable());
    }

    /// Draws pictures to look at, with `-Dlandscape=target`. This needs a graphics card, but no window: the option
    /// `-Dprism.order=d3d` in the place of `sw`.
    @Test
    @EnabledIfSystemProperty(named = "landscape", matches = ".+")
    void renderPictures() throws Exception {
        final var folder = Path.of(System.getProperty("landscape"));
        for (final var sound : List.of(Sound.STRANGER_THINGS, Sound.CHASE, Sound.OXYGENE_LEAD)) {
            Fx.write(Fx.call(() -> {
                final var player = Player.start(sound.piece());
                player.engine().press(0, 60);
                final var pane = open(player.engine());
                play(player, pane, 8);
                return pane.getScene().snapshot(null);
            }), folder.resolve("landscape-" + sound + ".png"));
        }
        Fx.write(Fx.call(() -> {
            final var player = Player.start(Sound.CHASE.piece());
            final var pane = open(player.engine());
            play(player, pane, 8);
            drag(pane, -110, 60);
            final var start = System.nanoTime();
            for (var picture = 0; picture < 200; picture++) {
                pane.advance(PICTURE);
                pane.getScene().snapshot(null);
            }
            System.getLogger(LandscapePaneTest.class.getName()).log(System.Logger.Level.INFO,
                    "A picture takes " + (System.nanoTime() - start) / 200 / 1000 + " microseconds");
            return pane.getScene().snapshot(null);
        }), folder.resolve("landscape-turned.png"));
    }
}
