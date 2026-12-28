package name.ulbricht.vco2.view;

import javafx.animation.AnimationTimer;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;

import name.ulbricht.vco2.engine.ScopeBuffer;

/// Shows the wave that is played.
public final class ScopeView extends Pane {

    /// How many samples are shown, 20 milliseconds.
    private static final int SHOWN = 960;

    /// How many samples are searched for the start of a wave, so that the picture stands still. Enough for 25 Hertz.
    private static final int SEARCHED = 1920;

    /// The number of samples between two points of the line.
    private static final int STEP = 4;

    /// The line keeps its points and moves them: new ones for every picture would be work for the garbage collector.
    private final MoveTo start = new MoveTo();
    private final LineTo[] points = new LineTo[SHOWN / STEP - 1];
    private final Path line = new Path(this.start);
    private final float[] samples = new float[SEARCHED + SHOWN];
    private final AnimationTimer timer = new AnimationTimer() {

        @Override
        public void handle(final long now) {
            draw();
        }
    };
    private ScopeBuffer buffer = new ScopeBuffer();

    /// Creates an empty picture. It moves as long as it is in a window.
    public ScopeView() {
        getStyleClass().add("scope");
        this.line.getStyleClass().add("scope-line");
        for (var index = 0; index < this.points.length; index++) {
            this.points[index] = new LineTo();
        }
        this.line.getElements().addAll(this.points);
        final var clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        getChildren().add(this.line);
        sceneProperty().flatMap(Scene::windowProperty).subscribe(window -> {
            if (window != null) {
                this.timer.start();
            } else {
                this.timer.stop();
            }
        });
    }

    /// Sets where the samples come from.
    ///
    /// @param newBuffer the samples played last
    void setBuffer(final ScopeBuffer newBuffer) {
        this.buffer = newBuffer;
    }

    /// Draws what was played last.
    void draw() {
        this.buffer.read(this.samples);
        final var first = findStart(this.samples, SEARCHED);
        this.start.setY(height(first));
        for (var index = 0; index < this.points.length; index++) {
            this.points[index].setX(getWidth() * (index + 1) / this.points.length);
            this.points[index].setY(height(first + (index + 1) * STEP));
        }
    }

    private double height(final int sample) {
        return getHeight() * (1 - this.samples[sample]) / 2;
    }

    /// Finds where a wave starts: at the steepest way up through zero.
    ///
    /// @param samples  the samples
    /// @param searched how many of them to look at
    /// @return the index of the first sample to show, 0 if there is no wave
    static int findStart(final float[] samples, final int searched) {
        var start = 0;
        var steepest = 0f;
        for (var index = 1; index < searched; index++) {
            final var rise = samples[index] - samples[index - 1];
            if (samples[index - 1] < 0 && samples[index] >= 0 && rise > steepest) {
                steepest = rise;
                start = index;
            }
        }
        return start;
    }
}
