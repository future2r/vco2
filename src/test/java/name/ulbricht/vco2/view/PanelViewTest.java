package name.ulbricht.vco2.view;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import javafx.event.EventType;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.PickResult;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TouchEvent;
import javafx.scene.input.TouchPoint;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Scale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Operates the front panel like a mouse and a finger do.
class PanelViewTest {

    /// The controls that are not on the front panel but beside the keys and in the bars.
    private static final Set<Control> BELOW_THE_PANEL = belowThePanel();

    private static Set<Control> belowThePanel() {
        final var controls = EnumSet.range(Control.KEYBOARD_INTERVAL, Control.DEVICE_PAN);
        controls.remove(Control.DEVICE_ON);
        return controls;
    }

    private final MainViewModel viewModel = new MainViewModel(new Engine(), new TestDialogs());

    @BeforeEach
    void setInitialPatch() {
        this.viewModel.setPatch(Patch.INITIAL);
    }

    @Test
    void everyControlAndJackIsOnThePanel() throws Exception {
        Fx.run(() -> {
            final var panel = open();
            final var controls = panel.getChildren().stream().filter(PanelControl.class::isInstance)
                    .map(child -> ((PanelControl) child).getControl()).toList();
            assertEquals(EnumSet.complementOf(EnumSet.copyOf(BELOW_THE_PANEL)), Set.copyOf(controls));
            assertEquals(controls.size(), Set.copyOf(controls).size(), "a control exists twice");

            final var jacks = panel.getChildren().stream().filter(JackView.class::isInstance)
                    .map(child -> ((JackView) child).getJack()).toList();
            assertEquals(EnumSet.complementOf(EnumSet.of(Jack.TEN_VOLTS)), Set.copyOf(jacks));
            assertEquals(jacks.size(), Set.copyOf(jacks).size(), "a jack exists twice");
        });
    }

    @Test
    void nothingCoversAnotherControl() throws Exception {
        Fx.run(() -> {
            final var parts = open().getChildren().stream()
                    .filter(child -> child instanceof PanelControl || child instanceof JackView).toList();
            for (final var part : parts) {
                for (final var other : parts) {
                    assertTrue(part == other || !part.getBoundsInParent().intersects(other.getBoundsInParent())
                            || part instanceof Fader && other instanceof Fader, part + " covers " + other);
                }
            }
        });
    }

    @Test
    void controlsAndViewModelFollowEachOther() throws Exception {
        Fx.run(() -> {
            final var panel = open();
            final var fader = fader(panel, Control.VCF_VCO1);
            this.viewModel.setPatch(Patch.INITIAL.with(Control.VCF_VCO1, 0.6));
            assertEquals(0.6, fader.getValue());
            fader.setValue(0.3);
            assertEquals(0.3, this.viewModel.getPatch().get(Control.VCF_VCO1));
        });
    }

    @Test
    void frequenciesStopAtTheNotesOfTheKeyboard() throws Exception {
        Fx.run(() -> {
            final var fader = fader(open(), Control.VCO1_FREQUENCY);
            fader.adjustValue(Scale.FREQUENCY.toPosition(445));
            assertEquals(440, Scale.FREQUENCY.toValue(fader.getValue()), 1e-6);
            fader.increment();
            assertEquals(466.16, Scale.FREQUENCY.toValue(fader.getValue()), 0.01);
            fader.adjustValue(1);
            assertEquals(1, fader.getValue(), 0.005);
        });
    }

    @Test
    void aFingerMovesAFader() throws Exception {
        Fx.run(() -> {
            final var fader = fader(open(), Control.VCF_VCO1);
            touch(fader, TouchEvent.TOUCH_PRESSED, 10, fader.getHeight() / 2);
            assertEquals(0.5, fader.getValue(), 0.01);
            touch(fader, TouchEvent.TOUCH_MOVED, 40, -20);
            assertEquals(1, fader.getValue());
        });
    }

    @Test
    void draggingUpTurnsAKnob() throws Exception {
        Fx.run(() -> {
            final var knob = (Knob) open().getChildren().stream().filter(Knob.class::isInstance).findFirst()
                    .orElseThrow();
            knob.setValue(0.5);
            mouse(knob, MouseEvent.MOUSE_PRESSED, new Point2D(25, 25), 1);
            mouse(knob, MouseEvent.MOUSE_DRAGGED, new Point2D(25, -20), 1);
            assertEquals(0.75, knob.getValue(), 0.001);
        });
    }

    @Test
    void aDoubleClickResets() throws Exception {
        Fx.run(() -> {
            final var fader = fader(open(), Control.VCA_VCF);
            fader.setValue(0.1);
            mouse(fader, MouseEvent.MOUSE_CLICKED, new Point2D(5, 5), 2);
            assertEquals(Control.VCA_VCF.initial(), fader.getValue());
        });
    }

    @Test
    void switchesMoveThroughTheirPositions() throws Exception {
        Fx.run(() -> {
            final var range = panelSwitch(open(), Control.PREAMP_RANGE);
            final var positions = new double[4];
            for (var click = 0; click < positions.length; click++) {
                range.fire();
                positions[click] = this.viewModel.getPatch().get(Control.PREAMP_RANGE);
            }
            assertEquals(List.of(0.5, 1.0, 0.0, 0.5), Arrays.stream(positions).boxed().toList());
        });
    }

    @Test
    void aCableIsPulledFromJackToJack() throws Exception {
        Fx.run(() -> {
            final var panel = open();
            final var output = jack(panel, Jack.HOLD);
            final var input = jack(panel, Jack.VCF_FM_IN_1);
            drag(output, input);
            assertEquals(Map.of(Jack.VCF_FM_IN_1, Jack.HOLD), this.viewModel.getPatch().cables());
            // shadow, cable and shine
            assertEquals(3, curves(panel).size());

            // beside a jack, the plug falls down
            drag(input, panel.lookup(".start-button"));
            assertEquals(Map.of(), this.viewModel.getPatch().cables());
            assertEquals(0, curves(panel).size());
        });
    }

    @Test
    void aShakyClickIsStillAClick() throws Exception {
        Fx.run(() -> {
            final var output = jack(open(), Jack.HOLD);
            mouse(output, MouseEvent.MOUSE_ENTERED, new Point2D(12, 12), 0);
            mouse(output, MouseEvent.MOUSE_PRESSED, new Point2D(12, 12), 1);
            mouse(output, MouseEvent.MOUSE_DRAGGED, new Point2D(17, 12), 1);
            mouse(output, MouseEvent.MOUSE_RELEASED, new Point2D(17, 12), 1);
            assertEquals(Optional.of(Jack.HOLD), this.viewModel.chosenJackProperty().get());
        });
    }

    @Test
    void smallScrollDistancesAreAddedUp() throws Exception {
        Fx.run(() -> {
            final var fader = fader(open(), Control.VCF_VCO1);
            for (var event = 0; event < 50; event++) {
                scroll(fader, 2);
            }
            assertEquals(0.04, fader.getValue(), 1e-9);
            scroll(fader, -40);
            assertEquals(0.02, fader.getValue(), 1e-9);
        });
    }

    @Test
    void theManualStartWorksWithoutAMouse() throws Exception {
        final var engine = new Engine();
        final var left = new float[Engine.BLOCK];
        Fx.run(() -> {
            final var panel = new PanelView();
            final var model = new MainViewModel(engine, new TestDialogs());
            panel.connect(model);
            model.setPatch(Patch.INITIAL.with(Control.VCF_VCO3, 1));
            final var button = (Button) panel.lookup(".start-button");
            button.arm();
            var peak = 0f;
            for (var block = 0; block < 100; block++) {
                engine.render(left, new float[Engine.BLOCK]);
                peak = Math.max(peak, left[0]);
            }
            assertTrue(peak > 0.01);
        });
    }

    @Test
    void clickingJacksPlugsACable() throws Exception {
        Fx.run(() -> {
            final var panel = open();
            jack(panel, Jack.AR).fire();
            jack(panel, Jack.VCF_FM_IN_2).fire();
            assertEquals(Map.of(Jack.VCF_FM_IN_2, Jack.AR), this.viewModel.getPatch().cables());
        });
    }

    @Test
    void theScopeStartsWithTheWave() {
        final var samples = new float[3000];
        for (var index = 0; index < samples.length; index++) {
            samples[index] = (float) Math.sin(2 * Math.PI * (index - 70) / 480);
        }
        assertEquals(70, ScopeView.findStart(samples, 1920) % 480, 1);
        assertEquals(0, ScopeView.findStart(new float[3000], 1920));
    }

    private PanelView open() {
        final var panel = new PanelView();
        panel.connect(this.viewModel);
        new Scene(panel, 1784, 865).getStylesheets().add(MainView.getStylesheet());
        panel.applyCss();
        panel.layout();
        return panel;
    }

    private static Set<Node> curves(final PanelView panel) {
        return panel.lookupAll("CubicCurve").stream().collect(Collectors.toSet());
    }

    private static Fader fader(final PanelView panel, final Control control) {
        return (Fader) control(panel, control);
    }

    private static PanelSwitch panelSwitch(final PanelView panel, final Control control) {
        return (PanelSwitch) control(panel, control);
    }

    private static Node control(final PanelView panel, final Control control) {
        return panel.getChildren().stream()
                .filter(child -> child instanceof final PanelControl found && found.getControl() == control)
                .findFirst().orElseThrow();
    }

    private static JackView jack(final PanelView panel, final Jack jack) {
        return (JackView) panel.getChildren().stream()
                .filter(child -> child instanceof final JackView found && found.getJack() == jack)
                .findFirst().orElseThrow();
    }

    /// Moves the mouse with a pressed button. All events go to the node where it was pressed.
    private static void drag(final Node from, final Node to) {
        final var start = new Point2D(12, 12);
        final var end = from.sceneToLocal(to.localToScene(start));
        mouse(from, MouseEvent.MOUSE_PRESSED, start, 1);
        mouse(from, MouseEvent.MOUSE_DRAGGED, start.midpoint(end), 1);
        mouse(from, MouseEvent.MOUSE_DRAGGED, end, 1);
        mouse(from, MouseEvent.MOUSE_RELEASED, end, 1);
    }

    private static void mouse(final Node node, final EventType<MouseEvent> type, final Point2D point,
            final int clicks) {
        final var scene = node.localToScene(point);
        node.fireEvent(new MouseEvent(type, scene.getX(), scene.getY(), scene.getX(), scene.getY(),
                MouseButton.PRIMARY, clicks, false, false, false, false, true, false, false, false, false, false,
                new PickResult(node, scene.getX(), scene.getY())));
    }

    private static void scroll(final Node node, final double distance) {
        node.fireEvent(new ScrollEvent(ScrollEvent.SCROLL, 0, 0, 0, 0, false, false, false, false, false, false,
                0, distance, 0, distance, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, new PickResult(node, 0, 0)));
    }

    private static void touch(final Node node, final EventType<TouchEvent> type, final double x, final double y) {
        final var scene = node.localToScene(x, y);
        final var point = new TouchPoint(1, TouchPoint.State.MOVED, scene.getX(), scene.getY(), scene.getX(),
                scene.getY(), node, new PickResult(node, scene.getX(), scene.getY()));
        node.fireEvent(new TouchEvent(type, point, List.of(point), 1, false, false, false, false));
    }
}
