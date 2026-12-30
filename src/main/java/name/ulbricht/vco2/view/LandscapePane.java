package name.ulbricht.vco2.view;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javafx.animation.AnimationTimer;
import javafx.geometry.Point2D;
import javafx.geometry.Point3D;
import javafx.scene.AmbientLight;
import javafx.scene.DirectionalLight;
import javafx.scene.Group;
import javafx.scene.PerspectiveCamera;
import javafx.scene.Scene;
import javafx.scene.SceneAntialiasing;
import javafx.scene.SubScene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.stage.Window;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.dsp.Spectrum;
import name.ulbricht.vco2.engine.ScopeBuffer;

/// Shows the spectrum of the last seconds as a landscape: the frequencies from left to right, the time from front to
/// back. The mouse turns it, the mouse wheel changes the distance, and a double click takes everything back.
final class LandscapePane extends Pane {

    private static final List<Integer> FREQUENCIES = List.of(50, 100, 200, 500, 1000, 2000, 5000, 10_000);

    /// The seconds between two labels.
    private static final int SECONDS = 2;

    /// The view at the beginning, in degrees.
    private static final double TURN = -20;
    private static final double TILT = 28;

    /// From the side or from above, but never from below.
    private static final double MIN_TILT = 4;
    private static final double MAX_TILT = 90;

    private static final double DEGREES_PER_PIXEL = 0.3;

    private static final double FIELD_OF_VIEW = 30;
    private static final double DISTANCE = 1900;
    private static final double MIN_ZOOM = 0.4;
    private static final double MAX_ZOOM = 2;
    private static final double ZOOM_PER_PIXEL = 1.002;

    /// In a window that is narrower in proportion, the landscape is further away.
    private static final double PROPORTION = 1.6;

    /// The distance between the landscape and its labels.
    private static final double MARGIN = 35;

    private final Landscape landscape = new Landscape();
    private final float[] samples = new float[Spectrum.SIZE];
    private final ScopeBuffer buffer;

    private final List<LandscapeStrip> strips;
    private final LandscapeFront front;
    private final Rotate turn = new Rotate(TURN, Rotate.Y_AXIS);
    private final Rotate tilt = new Rotate(-TILT, Rotate.X_AXIS);
    private final Translate distance = new Translate();
    private final PerspectiveCamera camera = new PerspectiveCamera(true);
    private double zoom = 1;

    private final List<Label> frequencies;
    private final List<Label> times;

    private Point2D mouse = Point2D.ZERO;

    private final AnimationTimer timer = new AnimationTimer() {

        private long before;

        @Override
        public void start() {
            this.before = System.nanoTime();
            super.start();
        }

        @Override
        public void handle(final long now) {
            advance(Math.max(0, now - this.before) / 1e9);
            this.before = now;
        }
    };

    /// Creates a flat landscape. It moves as long as its window is open.
    ///
    /// @param buffer the samples played last
    LandscapePane(final ScopeBuffer buffer) {
        this.buffer = buffer;
        getStyleClass().add("landscape");
        final var scale = draw("landscape-scale");
        this.strips = Stream.generate(() -> new LandscapeStrip(scale))
                .limit(Landscape.ROWS / LandscapeStrip.STEP + 2).toList();
        this.front = new LandscapeFront(draw("landscape-front"));
        final var sun = new DirectionalLight(Color.gray(0.9));
        sun.setDirection(new Point3D(0.8, 0.7, 0.45));
        final var world = new Group();
        world.getChildren().addAll(this.strips);
        world.getChildren().addAll(this.front, new AmbientLight(Color.gray(0.55)), sun);

        this.camera.setFieldOfView(FIELD_OF_VIEW);
        this.camera.setNearClip(10);
        this.camera.setFarClip(20_000);
        this.camera.getTransforms().addAll(new Translate(0, 0, LandscapeStrip.DEPTH / 2), this.turn, this.tilt,
                this.distance);
        final var picture = new SubScene(world, 1, 1, true, SceneAntialiasing.BALANCED);
        picture.setCamera(this.camera);
        picture.widthProperty().bind(widthProperty());
        picture.heightProperty().bind(heightProperty());

        this.frequencies = FREQUENCIES.stream().map(ControlTexts::frequency).map(LandscapePane::label).toList();
        this.times = IntStream.rangeClosed(0, Landscape.ROWS / Landscape.ROWS_PER_SECOND / SECONDS)
                .mapToObj(number -> number == 0 ? Messages.format("landscape.now")
                        : Messages.format("landscape.ago", number * SECONDS)).map(LandscapePane::label).toList();
        final var hint = label(Messages.format("landscape.hint"));
        hint.relocate(12, 8);
        getChildren().add(picture);
        getChildren().addAll(this.frequencies);
        getChildren().addAll(this.times);
        getChildren().add(hint);

        addEventHandler(MouseEvent.MOUSE_PRESSED, event -> this.mouse = new Point2D(event.getX(), event.getY()));
        addEventHandler(MouseEvent.MOUSE_DRAGGED, this::follow);
        addEventHandler(MouseEvent.MOUSE_CLICKED, this::reset);
        addEventHandler(ScrollEvent.SCROLL, this::scroll);
        sceneProperty().flatMap(Scene::windowProperty).flatMap(Window::showingProperty).orElse(false)
                .subscribe(this::run);
    }

    private static Label label(final String text) {
        final var label = new Label(text);
        label.getStyleClass().add("landscape-label");
        return label;
    }

    /// Draws the colors that the style sheet defines, because it cannot reach the landscape itself.
    private static Image draw(final String styleClass) {
        final var region = new Region();
        region.getStyleClass().add(styleClass);
        final var scene = new Scene(region, 256, 16);
        scene.getStylesheets().add(MainView.getStylesheet());
        return scene.snapshot(null);
    }

    private void run(final boolean showing) {
        if (showing) {
            // what was heard while the window was closed is unknown
            this.landscape.clear();
            this.strips.forEach(LandscapeStrip::reset);
            this.timer.start();
        } else {
            this.timer.stop();
        }
    }

    /// Lets time pass and shows what was played last.
    ///
    /// @param seconds the time since the last picture
    void advance(final double seconds) {
        this.buffer.read(this.samples);
        this.landscape.advance(seconds, this.samples);
        final var last = (long) this.landscape.now() / LandscapeStrip.STEP;
        for (var number = last - this.strips.size() + 1; number <= last; number++) {
            final var strip = this.strips.get((int) Math.floorMod(number, (long) this.strips.size()));
            strip.setVisible((number + 1) * LandscapeStrip.STEP > this.landscape.end());
            if (strip.isVisible()) {
                strip.show(this.landscape, number);
            }
        }
        this.front.show(this.landscape);
    }

    private void follow(final MouseEvent event) {
        if (event.isPrimaryButtonDown()) {
            this.turn.setAngle(this.turn.getAngle() + (event.getX() - this.mouse.getX()) * DEGREES_PER_PIXEL);
            this.tilt.setAngle(-Math.clamp((event.getY() - this.mouse.getY()) * DEGREES_PER_PIXEL
                    - this.tilt.getAngle(), MIN_TILT, MAX_TILT));
            requestLayout();
        }
        this.mouse = new Point2D(event.getX(), event.getY());
    }

    private void scroll(final ScrollEvent event) {
        this.zoom = Math.clamp(this.zoom * Math.pow(ZOOM_PER_PIXEL, -event.getDeltaY()), MIN_ZOOM, MAX_ZOOM);
        requestLayout();
        event.consume();
    }

    private void reset(final MouseEvent event) {
        if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
            this.turn.setAngle(TURN);
            this.tilt.setAngle(-TILT);
            this.zoom = 1;
            requestLayout();
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (getWidth() > 0 && getHeight() > 0) {
            this.distance.setZ(-DISTANCE * this.zoom * Math.max(1, PROPORTION * getHeight() / getWidth()));
            placeLabels();
        }
    }

    /// Puts the labels at the edges that face the user.
    private void placeLabels() {
        final var angle = Math.toRadians(this.turn.getAngle());
        final var z = Math.cos(angle) >= 0 ? -MARGIN : LandscapeStrip.DEPTH + MARGIN;
        for (var index = 0; index < FREQUENCIES.size(); index++) {
            place(this.frequencies.get(index),
                    (Landscape.position(FREQUENCIES.get(index)) - 0.5) * LandscapeStrip.WIDTH, z);
        }
        final var x = (LandscapeStrip.WIDTH / 2 + MARGIN) * (Math.sin(angle) <= 0 ? 1 : -1);
        for (var index = 0; index < this.times.size(); index++) {
            place(this.times.get(index), x,
                    LandscapeStrip.DEPTH * index * SECONDS * Landscape.ROWS_PER_SECOND / Landscape.ROWS);
        }
    }

    /// Puts a label where the camera sees a point on the ground.
    private void place(final Label label, final double x, final double z) {
        final var seen = this.camera.parentToLocal(new Point3D(x, 0, z));
        final var scale = getHeight() / 2 / Math.tan(Math.toRadians(FIELD_OF_VIEW / 2)) / seen.getZ();
        label.setVisible(seen.getZ() > this.camera.getNearClip());
        label.relocate(Math.rint(getWidth() / 2 + seen.getX() * scale - label.prefWidth(-1) / 2),
                Math.rint(getHeight() / 2 + seen.getY() * scale - label.prefHeight(-1) / 2));
    }
}
