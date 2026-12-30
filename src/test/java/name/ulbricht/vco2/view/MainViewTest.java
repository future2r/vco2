package name.ulbricht.vco2.view;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.css.PseudoClass;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.event.EventType;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.lesson.Lesson;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
    void messagesHaveTheColorsOfTheApplication() throws Exception {
        assertEquals(List.of(MainView.getStylesheet()), Fx.call(() -> List.copyOf(
                FxDialogs.create(Alert.AlertType.ERROR, "", ButtonType.OK).getDialogPane().getStylesheets())));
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
            // each entry is only as tall as its two lines
            entries.forEach(entry -> assertEquals(50, entry.getLayoutBounds().getHeight(), 20));
            assertEquals(Sound.values().length, entries.size());
            assertEquals(List.of(Sound.OXYGENE_LEAD.title()), current(library));
            entries.stream().map(Button.class::cast)
                    .filter(entry -> entry.getAccessibleText().equals(Sound.BASIC.title())).forEach(Button::fire);
            assertFalse(library.isVisible());
            assertEquals(Sound.BASIC.title(), ((Label) scene.getRoot().lookup(".sound-name")).getText());

            assertEquals(List.of(Sound.BASIC.title()), current(library));

            button.fire();
            Event.fireEvent(button, key(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE));
            assertFalse(library.isVisible());
            return null;
        });
    }

    private static List<String> current(final Node library) {
        final var current = PseudoClass.getPseudoClass("current");
        return library.lookupAll(".sound").stream().filter(entry -> entry.getPseudoClassStates().contains(current))
                .map(Node::getAccessibleText).toList();
    }

    @Test
    void theLibraryShowsOneGroup() throws Exception {
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(open());
            newStage.show();
            return newStage;
        });
        try {
            final var root = stage.getScene().getRoot();
            Fx.run(() -> ((ToggleButton) root.lookup(".toggle-button")).fire());
            final var library = root.lookup(".library");
            final var filters = ((Parent) library.lookup(".library-filters")).getChildrenUnmodifiable().stream()
                    .map(ToggleButton.class::cast).toList();
            assertEquals(1 + Sound.Group.values().length, filters.size());
            for (final var group : Sound.Group.values()) {
                Fx.run(() -> filters.get(1 + group.ordinal()).fire());
                waitForPulses(stage.getScene());
                Fx.call(() -> {
                    write(stage.getScene(), "library-" + group);
                    assertEquals(titles(group), shown(library));
                    assertEquals(group == Sound.Group.PIECES, library.lookupAll(".sound-play").stream()
                            .anyMatch(node -> ((Label) node).getText().equals("Piece · 4 devices")));
                    assertEquals(0, library.lookupAll(".sound-group").size());
                    return null;
                });
            }
            Fx.run(() -> {
                // a second click changes nothing
                filters.getLast().fire();
                assertTrue(filters.getLast().isSelected());
                assertEquals(titles(Sound.Group.BASICS), shown(library));

                filters.getFirst().fire();
                assertEquals(Sound.values().length, shown(library).size());
                assertEquals(Sound.Group.values().length, library.lookupAll(".sound-group").size());
            });
        } finally {
            Fx.run(stage::hide);
        }
    }

    private static Set<String> titles(final Sound.Group group) {
        return Stream.of(Sound.values()).filter(sound -> sound.group() == group).map(Sound::title)
                .collect(Collectors.toSet());
    }

    private static Set<String> shown(final Node library) {
        return library.lookupAll(".sound").stream().map(Node::getAccessibleText).collect(Collectors.toSet());
    }

    @Test
    void theLibraryTellsAboutTheFocusedSound() throws Exception {
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(open());
            newStage.show();
            return newStage;
        });
        try {
            Fx.call(() -> {
                final var root = stage.getScene().getRoot();
                ((ToggleButton) root.lookup(".toggle-button")).fire();
                final var library = root.lookup(".library");
                library.lookupAll(".sound").stream()
                        .filter(entry -> entry.getAccessibleText().equals(Sound.POPCORN.title()))
                        .findFirst().orElseThrow().requestFocus();
                final var source = (Label) library.lookup(".library-source");
                assertEquals(Sound.POPCORN.source(), source.getText());

                ((ToggleButton) root.lookup(".toggle-button")).fire();
                ((ToggleButton) root.lookup(".toggle-button")).fire();
                assertEquals(Messages.format("library.hint"), source.getText());
                return null;
            });
        } finally {
            Fx.run(stage::hide);
        }
    }

    /// Every point marks its controls and jacks and opens the tab they are on.
    @Test
    void theExplanationShowsWhatItIsAbout() throws Exception {
        final var loader = Fx.call(() -> MainView.load(new Engine()));
        final var viewModel = loader.<MainViewController>getController().getViewModel();
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(show(loader.getRoot()));
            newStage.show();
            return newStage;
        });
        try {
            final var root = stage.getScene().getRoot();
            final var pane = root.lookup(".explanation");
            final var button = (ToggleButton) root.lookup(".explanation-button");
            Fx.run(viewModel.lessons()::open);
            assertTrue(button.isDisabled());
            for (final var sound : Sound.values()) {
                Fx.run(() -> viewModel.sounds().load(sound));
                assertFalse(button.isDisabled(), sound.toString());
                if (!button.isSelected()) {
                    Fx.run(button::fire);
                }
                assertTrue(pane.isVisible(), sound.toString());
                for (final var point : sound.points()) {
                    waitForPulses(stage.getScene());
                    Fx.run(() -> ((ToggleButton) pane.lookupAll(".toggle-button").stream()
                            .filter(node -> ((ToggleButton) node).getText().endsWith(point.title())).findFirst()
                            .orElseThrow()).fire());
                    waitForPulses(stage.getScene());
                    Fx.call(() -> {
                        assertEquals(point.marks().device(), viewModel.getDevice());
                        assertEquals(1, pane.lookupAll(".toggle-button").stream()
                                .filter(node -> ((ToggleButton) node).isSelected()).count());
                        assertEquals(point.marks().controls().size() + point.marks().jacks().size(), hinted(root),
                                point.toString());
                        final var drawer = (TabPane) root.lookup(".drawer");
                        final var shown = drawer.getSelectionModel().getSelectedItem();
                        assertTrue(drawer.getTabs().stream().filter(tab -> tab != shown)
                                .allMatch(tab -> hinted((Parent) tab.getContent()) == 0), point.toString());
                        if (point.index() == 0) {
                            write(stage.getScene(), "explanation-" + sound);
                        }
                        return null;
                    });
                }
            }
            Fx.run(() -> viewModel.sounds().load(Sound.POPCORN));
            Fx.run(button::fire);
            assertFalse(pane.isVisible());
            assertEquals(0, hinted(root));
        } finally {
            Fx.run(stage::hide);
        }
    }

    /// The button and the menu item do the same and agree.
    @Test
    void theExplanationIsInTheMenu() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var root = show(loader.getRoot()).getRoot();
            final var viewModel = loader.<MainViewController>getController().getViewModel();
            final var pane = root.lookup(".explanation");
            final var item = checkItem(root, "menu.view.explanation");
            final var button = (ToggleButton) root.lookup(".explanation-button");
            viewModel.lessons().open();
            assertTrue(item.isDisable());
            viewModel.sounds().load(Sound.POPCORN);
            assertFalse(item.isDisable());

            item.fire();
            assertTrue(pane.isVisible() && button.isSelected() && item.isSelected());
            button.fire();
            assertFalse(pane.isVisible() || button.isSelected() || item.isSelected());
            button.fire();
            assertTrue(pane.isVisible() && button.isSelected() && item.isSelected());
            item.fire();
            assertFalse(pane.isVisible() || button.isSelected() || item.isSelected());
            return null;
        });
    }

    /// Every step marks all of its controls and jacks and explains them beside the panel.
    @Test
    void theIntroductionLeadsThroughAllSteps() throws Exception {
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(open());
            newStage.show();
            return newStage;
        });
        try {
            final var root = stage.getScene().getRoot();
            final var pane = root.lookup(".lesson");
            final var width = panelWidth(root);
            assertFalse(pane.isVisible());
            Fx.run(() -> menus(root).getLast().getItems().getFirst().fire());
            assertTrue(pane.isVisible());
            Optional<LessonStep> step = Optional.of(Lesson.values()[0].first());
            while (step.isPresent()) {
                final var shown = step.get();
                waitForPulses(stage.getScene());
                Fx.call(() -> {
                    assertEquals(shown.controls().size() + shown.jacks().size() + shown.places().size(),
                            hinted(root), shown.toString());
                    assertEquals(switch (shown.lesson()) {
                        case SEQUENCER -> 1;
                        case STRINGS -> 2;
                        default -> 0;
                    }, ((TabPane) root.lookup(".drawer")).getSelectionModel().getSelectedIndex(), shown.toString());
                    assertTrue(pane.lookupAll(".label").stream()
                            .anyMatch(label -> ((Label) label).getText().equals(shown.task())), shown.toString());
                    write(stage.getScene(), "lesson-" + shown.lesson() + "-" + (shown.index() + 1));
                    return null;
                });
                step = shown.next();
                if (step.isPresent()) {
                    Fx.run(() -> button(pane, "Next").fire());
                }
            }
            assertTrue(button(pane, "Next").isDisabled());
            assertTrue(panelWidth(root) < width);
            Fx.run(() -> button(pane, "✕").fire());
            assertFalse(pane.isVisible());
            assertEquals(0, hinted(root));
        } finally {
            Fx.run(stage::hide);
        }
    }

    /// A marked jack still shows that a cable starts there.
    @Test
    void aMarkedJackShowsThatItIsChosen() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var root = show(loader.getRoot()).getRoot();
            final var viewModel = loader.<MainViewController>getController().getViewModel();
            viewModel.lessons().show(Lesson.CABLES.first());
            final var jack = root.lookupAll(".jack").stream().map(JackView.class::cast)
                    .filter(view -> view.getJack() == Jack.VCO2_SAWTOOTH).findFirst().orElseThrow();
            root.applyCss();
            final var marked = jack.getBackground();
            viewModel.choose(Jack.VCO2_SAWTOOTH);
            root.applyCss();
            assertNotEquals(marked, jack.getBackground());
            return null;
        });
    }

    /// Waits until the scene has been laid out and drawn.
    private static void waitForPulses(final Scene scene) throws Exception {
        for (var pulse = 0; pulse < 2; pulse++) {
            final var drawn = new CountDownLatch(1);
            Fx.run(() -> {
                scene.addPostLayoutPulseListener(new Runnable() {
                    @Override
                    public void run() {
                        scene.removePostLayoutPulseListener(this);
                        drawn.countDown();
                    }
                });
                Platform.requestNextPulse();
            });
            assertTrue(drawn.await(10, TimeUnit.SECONDS));
        }
    }

    private static double panelWidth(final Parent root) {
        final var panel = root.lookup(".panel");
        return panel.localToScene(panel.getLayoutBounds()).getWidth();
    }

    private static long hinted(final Parent root) {
        final var hinted = PseudoClass.getPseudoClass("hinted");
        return root.lookupAll("*").stream()
                .filter(node -> node.getPseudoClassStates().contains(hinted)).count();
    }

    private static CheckMenuItem checkItem(final Parent root, final String key) {
        return menus(root).stream().flatMap(menu -> menu.getItems().stream())
                .filter(CheckMenuItem.class::isInstance).map(CheckMenuItem.class::cast)
                .filter(item -> item.getText().equals(Messages.format(key))).findFirst().orElseThrow();
    }

    private static Button button(final Node parent, final String text) {
        return parent.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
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

    private static List<Menu> menus(final Node root) {
        return ((MenuButton) root.lookup(".main-menu")).getItems().stream().map(Menu.class::cast).toList();
    }

    /// The keys of the menu work although the menu is closed, and every icon tells what it does.
    @Test
    void theMenuIsBehindAButton() throws Exception {
        final var stage = Fx.call(() -> {
            final var newStage = new Stage();
            newStage.setScene(open());
            newStage.show();
            return newStage;
        });
        try {
            final var root = stage.getScene().getRoot();
            final var start = (ToggleButton) root.lookup(".run-button");
            press(stage, KeyCode.F5);
            assertTrue(Fx.call(start::isSelected));
            final var menu = (MenuButton) root.lookup(".main-menu");
            press(stage, KeyCode.F10);
            assertTrue(Fx.call(menu::isShowing));
            Fx.run(() -> {
                menu.hide();
                final var buttons = root.lookupAll(".icon-button").stream().map(ButtonBase.class::cast).toList();
                assertEquals(7, buttons.size());
                buttons.forEach(button -> assertTrue(
                        button.getTooltip().getText().startsWith(button.getAccessibleText())));
            });
        } finally {
            Fx.run(stage::hide);
        }
    }

    /// macOS shows the menus at the top of the screen.
    @Test
    void theMenusMoveToAMenuBar() throws Exception {
        Fx.run(() -> {
            try {
                final var loader = MainView.load(new Engine());
                final var root = show(loader.getRoot()).getRoot();
                final var expected = menus(root);
                loader.<MainViewController>getController().useMenuBar();
                root.applyCss();
                assertEquals(expected, ((MenuBar) root.lookup(".menu-bar")).getMenus());
                assertFalse(root.lookup(".main-menu").isVisible());
            } catch (final IOException e) {
                throw new UncheckedIOException(e);
            }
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
            final var expected = EnumSet.range(Control.KEYBOARD_INTERVAL, Control.ECHO_MIX);
            expected.addAll(EnumSet.range(Control.STEP_1, Control.GATE_16));
            expected.add(Control.DEVICE_SEQUENCED);
            assertEquals(expected, Set.copyOf(controls));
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
            final var running = viewModel.runningProperty();
            final var lit = PseudoClass.getPseudoClass("lit");
            running.set(true);
            engine.render(new float[Engine.BLOCK], new float[Engine.BLOCK]);
            pane.showStep();
            final var lamps = pane.getChildren().stream().filter(Circle.class::isInstance).toList();
            assertEquals(Engine.STEPS, lamps.size());
            assertTrue(lamps.getFirst().getPseudoClassStates().contains(lit));
            running.set(false);
            engine.render(new float[Engine.BLOCK], new float[Engine.BLOCK]);
            pane.showStep();
            assertFalse(lamps.getFirst().getPseudoClassStates().contains(lit));

            final var labels = pane.getChildren().stream().filter(Label.class::isInstance).map(Label.class::cast)
                    .map(Label::getText).toList();
            assertEquals(List.of("C2", "C3", "G2", "C3", "D♯2"), labels.subList(0, 5));
            viewModel.clearSequence();
            assertEquals(0, viewModel.getPatch().get(Control.GATE_1));
            assertEquals(0, viewModel.getPatch().get(Control.STEP_16));
            return null;
        });
    }

    /// Four devices and the rhythm stand above the panel; a click on a name shows the device on the panel.
    @Test
    void theBarShowsTheDevices() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var scene = show(loader.getRoot());
            final var root = scene.getRoot();
            final var viewModel = loader.<MainViewController>getController().getViewModel();
            final var devices = root.lookupAll(".device").stream().filter(DevicePane.class::isInstance)
                    .map(DevicePane.class::cast).toList();
            assertEquals(List.of(0, 1, 2, 3), devices.stream().map(DevicePane::getDevice).toList());
            viewModel.sounds().load(Sound.CHASE);
            viewModel.positionProperty(1, Control.VCF_RING).set(0.6);
            ((Button) devices.get(1).lookup(".device-name")).fire();
            assertEquals(1, viewModel.getDevice());
            assertEquals(List.of("device-2"),
                    root.getStyleClass().stream().filter(name -> name.startsWith("device-")).toList());
            final var chosen = PseudoClass.getPseudoClass("chosen");
            assertEquals(List.of(devices.get(1)),
                    devices.stream().filter(pane -> pane.getPseudoClassStates().contains(chosen)).toList());
            final var ring = root.lookupAll(".fader").stream().map(Fader.class::cast)
                    .filter(fader -> fader.getControl() == Control.VCF_RING).findFirst().orElseThrow();
            assertEquals(0.6, ring.getValue());
            ring.setValue(0.2);
            assertEquals(0, viewModel.positionProperty(0, Control.VCF_RING).get());
            assertEquals(0.2, viewModel.positionProperty(1, Control.VCF_RING).get());

            final var rhythms = (MenuButton) root.lookup(".rhythm-list");
            ((CheckMenuItem) rhythms.getItems().getFirst()).fire();
            assertEquals(1, viewModel.positionProperty(Control.RHYTHM_SWING).get());
            assertEquals("Swing + Rock", rhythms.getText());
            root.applyCss();
            root.layout();
            write(scene, "devices");
            return null;
        });
    }

    /// Even in the smallest window, every device has its name and its controls.
    @Test
    void theBarFitsIntoTheSmallestWindow() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var scene = new Scene(loader.getRoot(), 880, 600);
            final var root = scene.getRoot();
            loader.<MainViewController>getController().getViewModel().sounds().load(Sound.CHASE);
            // the bar learns its width from the first layout
            for (var pass = 0; pass < 2; pass++) {
                root.applyCss();
                root.layout();
            }
            write(scene, "narrow");
            final var rhythm = root.lookup(".rhythm");
            assertTrue(rhythm.localToScene(rhythm.getLayoutBounds()).getMaxX() <= scene.getWidth());
            for (final var pane : root.lookupAll(".device")) {
                assertTrue(pane.lookup(".fader").getLayoutBounds().getWidth() >= 40);
                final var power = pane.lookup(".device-power");
                assertTrue(power.getLayoutX() + power.getLayoutBounds().getWidth()
                        <= pane.getLayoutBounds().getWidth());
            }
            for (final var name : root.lookupAll(".device-name")) {
                assertTrue(name.getLayoutBounds().getWidth() >= Math.min(30, name.prefWidth(-1) - 1));
            }
            return null;
        });
    }

    /// The pencil turns the name into a text field, in which the letters do not play.
    @Test
    void aNameIsChangedInPlace() throws Exception {
        Fx.call(() -> {
            final var loader = MainView.load(new Engine());
            final var scene = show(loader.getRoot());
            final var viewModel = loader.<MainViewController>getController().getViewModel();
            final var pane = scene.getRoot().lookupAll(".device").stream().filter(DevicePane.class::isInstance)
                    .map(DevicePane.class::cast).toList().get(1);
            final var pencil = (Button) pane.lookup(".device-rename");
            final var field = (TextField) pane.lookup(".device-name-field");
            final var name = pane.lookup(".device-name");

            pencil.fire();
            assertTrue(field.isVisible());
            assertFalse(name.isVisible());
            assertEquals(field, scene.getFocusOwner());
            assertEquals("Basic Sound", field.getSelectedText());
            Event.fireEvent(field, key(KeyEvent.KEY_PRESSED, KeyCode.A));
            final var held = PseudoClass.getPseudoClass("held");
            assertTrue(scene.getRoot().lookupAll(".white-key").stream()
                    .noneMatch(node -> node.getPseudoClassStates().contains(held)));
            field.setText("Bass");
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            write(scene, "rename");
            field.fireEvent(new ActionEvent());
            assertEquals("Bass", viewModel.getPiece().device(1).name());
            assertFalse(field.isVisible());
            assertEquals(name, scene.getFocusOwner());

            pencil.fire();
            field.setText("Lead");
            Event.fireEvent(field, key(KeyEvent.KEY_PRESSED, KeyCode.ESCAPE));
            assertFalse(field.isVisible());
            assertEquals("Bass", viewModel.getPiece().device(1).name());

            pencil.fire();
            field.setText("Lead");
            Event.fireEvent(field, press());
            assertTrue(field.isVisible());
            Event.fireEvent(scene.getRoot(), press());
            assertEquals("Lead", viewModel.getPiece().device(1).name());
            return null;
        });
    }

    /// Saving, loading and leaving do not wait until the user has finished typing.
    @Test
    void aNameBeingTypedIsNotLost(@TempDir final Path folder) throws Exception {
        Fx.run(() -> {
            final var dialogs = new TestDialogs();
            final var viewModel = new MainViewModel(new Engine(), dialogs);
            final var pane = new DevicePane();
            pane.setDevice(3);
            pane.connect(viewModel, new SimpleBooleanProperty());
            show(pane);
            final var field = (TextField) pane.lookup(".device-name-field");

            dialogs.choose(folder.resolve("mine.vco2"));
            assertTrue(viewModel.sounds().save());
            pane.rename();
            field.setText("Pad");
            assertTrue(viewModel.sounds().save());
            assertFalse(field.isVisible());
            assertEquals("Pad", viewModel.getPiece().device(3).name());
            assertFalse(viewModel.sounds().dirtyProperty().get());

            pane.rename();
            field.setText("Lead");
            assertFalse(viewModel.confirmExit());
            assertEquals(1, dialogs.questions());
            assertEquals("Lead", viewModel.getPiece().device(3).name());

            // the unused devices of all sounds have the same name
            dialogs.answer(Dialogs.Answer.DISCARD);
            viewModel.sounds().load(Sound.POPCORN);
            pane.rename();
            field.setText("Pad");
            viewModel.sounds().load(Sound.PULSTAR);
            assertFalse(field.isVisible());
            assertEquals(Sound.PULSTAR.piece(), viewModel.getPiece());
        });
    }

    private static MouseEvent press() {
        return new MouseEvent(MouseEvent.MOUSE_PRESSED, 0, 0, 0, 0, MouseButton.PRIMARY, 1, false, false, false, false,
                true, false, false, false, false, true, null);
    }

    /// The sequencer runs on within its lesson, but does not take the keyboard away from another one.
    @Test
    void otherLessonsStopTheSequencer() throws Exception {
        Fx.call(() -> {
            final var viewModel = new MainViewModel(new Engine(), new TestDialogs());
            final var running = viewModel.runningProperty();
            viewModel.lessons().show(Lesson.SEQUENCER.first());
            running.set(true);
            viewModel.lessons().next();
            assertTrue(running.get());
            viewModel.lessons().show(Lesson.OWN_SOUND.first());
            assertFalse(running.get());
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
            final var item = checkItem(stage.getScene().getRoot(), "menu.view.fullScreen");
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
