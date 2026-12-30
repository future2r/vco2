package name.ulbricht.vco2.view;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.scene.Group;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.CubicCurve;
import javafx.scene.shape.Rectangle;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

/// The front panel. The FXML file contains the print, the controls and the jacks; this class connects them with the
/// view model and draws the cables.
public final class PanelView extends Pane {

    /// How far a cable hangs down: a fixed part and one that grows with the distance of its ends.
    private static final double SAG = 90;
    private static final double SAG_GROWTH = 0.22;

    private static final double SHADOW_X = 6;
    private static final double SHADOW_Y = 9;

    private static final double PLUG_WIDTH = 16;

    /// How far a plug stands out of the jack.
    private static final double PLUG_LENGTH = 9;

    private static final PseudoClass OFF = PseudoClass.getPseudoClass("off");

    @FXML
    private Pane cablePane;
    @FXML
    private Button startButton;
    @FXML
    private Circle lamp;

    private final Map<Jack, JackView> jacks = new EnumMap<>(Jack.class);
    private MainViewModel viewModel;

    /// Whether the mouse pulls a cable out of a jack, instead of clicking on the jack.
    private boolean dragging;
    private Optional<Point2D> looseEnd = Optional.empty();

    /// Creates a panel that is not connected.
    public PanelView() {
        Fxml.loadInto(this);
    }

    /// Connects the panel. This is done once.
    ///
    /// @param newViewModel the state of the window
    void connect(final MainViewModel newViewModel) {
        this.viewModel = newViewModel;
        PanelControls.connect(this, newViewModel);
        for (final var child : getChildren()) {
            if (child instanceof final JackView jack) {
                this.jacks.put(jack.getJack(), jack);
                connect(jack);
            }
        }
        this.startButton.setAccessibleText("Manual start");
        this.startButton.armedProperty().subscribe(newViewModel::setManualStart);
        getChildren().stream().filter(PanelSwitch.class::isInstance).map(PanelSwitch.class::cast)
                .filter(power -> power.getControl() == Control.DEVICE_ON).forEach(power -> power.valueProperty()
                        .subscribe(on -> this.lamp.pseudoClassStateChanged(OFF, on.doubleValue() < 0.5)));
        newViewModel.cablesProperty().subscribe(this::drawCables);
        newViewModel.chosenJackProperty().subscribe(this::drawCables);
        newViewModel.marksProperty().subscribe(marks -> Hint.show(this, marks));
    }

    private void connect(final JackView view) {
        view.setOnAction(_ -> {
            if (!this.dragging) {
                this.viewModel.choose(view.getJack());
            }
        });
        view.addEventHandler(MouseEvent.MOUSE_PRESSED, _ -> this.dragging = false);
        view.addEventHandler(MouseEvent.MOUSE_DRAGGED, event -> {
            // within the jack, it is still a click
            if (!this.dragging && event.isPrimaryButtonDown() && !view.contains(event.getX(), event.getY())) {
                this.dragging = true;
                this.viewModel.pull(view.getJack());
            }
            if (this.dragging) {
                moveLooseEnd(event);
            }
        });
        view.addEventHandler(MouseEvent.MOUSE_RELEASED, event -> {
            if (this.dragging) {
                this.looseEnd = Optional.empty();
                this.viewModel.plug(jackAt(sceneToLocal(event.getSceneX(), event.getSceneY())));
            }
        });
    }

    private void moveLooseEnd(final MouseEvent event) {
        this.looseEnd = Optional.of(sceneToLocal(event.getSceneX(), event.getSceneY()));
        drawCables();
    }

    private Optional<Jack> jackAt(final Point2D point) {
        return this.jacks.values().stream().filter(jack -> jack.getBoundsInParent().contains(point))
                .map(JackView::getJack).findFirst();
    }

    private void drawCables() {
        final var chosen = this.viewModel.chosenJackProperty().get();
        this.jacks.forEach((jack, view) -> view.setChosen(chosen.filter(jack::equals).isPresent()));
        final var shadows = new Group();
        final var cables = new Group();
        this.viewModel.cablesProperty().get().forEach((input, output) ->
                drawCable(this.jacks.get(output).center(), this.jacks.get(input).center(), shadows, cables));
        chosen.ifPresent(jack -> this.looseEnd.ifPresent(end ->
                drawCable(this.jacks.get(jack).center(), end, shadows, cables)));
        this.cablePane.getChildren().setAll(shadows, cables);
    }

    private static void drawCable(final Point2D from, final Point2D to, final Group shadows, final Group cables) {
        final var shadow = curve(from, to, "cable-shadow");
        shadow.setTranslateX(SHADOW_X);
        shadow.setTranslateY(SHADOW_Y);
        shadows.getChildren().add(shadow);
        cables.getChildren().addAll(curve(from, to, "cable"), curve(from, to, "cable-shine"), plug(from), plug(to));
    }

    private static CubicCurve curve(final Point2D from, final Point2D to, final String styleClass) {
        final var sag = SAG + Math.abs(from.getX() - to.getX()) * SAG_GROWTH;
        final var curve = new CubicCurve(from.getX(), from.getY(), from.getX(), from.getY() + sag, to.getX(),
                to.getY() + sag, to.getX(), to.getY());
        curve.getStyleClass().add(styleClass);
        return curve;
    }

    private static Rectangle plug(final Point2D jack) {
        final var plug = new Rectangle(jack.getX() - PLUG_WIDTH / 2, jack.getY() - PLUG_WIDTH / 2, PLUG_WIDTH,
                PLUG_WIDTH + PLUG_LENGTH);
        plug.getStyleClass().add("plug");
        return plug;
    }
}
