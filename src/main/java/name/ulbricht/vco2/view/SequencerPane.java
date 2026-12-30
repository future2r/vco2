package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.animation.AnimationTimer;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.Pane;
import javafx.scene.shape.Circle;

import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.patch.Control;

/// The sequencer with a knob, a switch and a lamp for each step.
public final class SequencerPane extends Pane {

    private static final PseudoClass LIT = PseudoClass.getPseudoClass("lit");

    @FXML
    private ToggleButton startButton;
    @FXML
    private Label tempoLabel;

    /// What is above and below the knobs, by step.
    private final List<Node> lamps = new ArrayList<>();
    private final List<Label> noteLabels = new ArrayList<>();

    private MainViewModel viewModel;
    private int shown = -1;

    private final AnimationTimer timer = new AnimationTimer() {
        @Override
        public void handle(final long now) {
            showStep();
        }
    };

    /// Creates a sequencer that is not connected.
    public SequencerPane() {
        Fxml.loadInto(this);
        for (final var child : getChildren()) {
            if (child instanceof final Circle lamp) {
                this.lamps.add(lamp);
            } else if (child instanceof final Label label && label != this.tempoLabel) {
                this.noteLabels.add(label);
            }
        }
        sceneProperty().flatMap(Scene::windowProperty).subscribe(window -> {
            if (window != null) {
                this.timer.start();
            } else {
                this.timer.stop();
            }
        });
    }

    /// Connects the sequencer. This is done once.
    ///
    /// @param newViewModel the state of the window
    void connect(final MainViewModel newViewModel) {
        this.viewModel = newViewModel;
        PanelControls.connect(this, newViewModel);
        bindText(this.tempoLabel, Control.TEMPO);
        for (var step = 0; step < this.noteLabels.size(); step++) {
            bindText(this.noteLabels.get(step), Control.step(step));
        }
        this.startButton.selectedProperty().subscribe(newViewModel::setSequencerRunning);
        newViewModel.marksProperty().subscribe(marks -> Hint.show(this, marks));
        newViewModel.lessons().stepProperty().subscribe(this::prepare);
    }

    private void prepare(final Optional<LessonStep> step) {
        final var sequenced = step.filter(LessonStep::isSequenced).isPresent();
        Hint.mark(this.startButton, sequenced);
        if (step.isPresent() && !sequenced) {
            // it would keep the keys from sounding
            this.startButton.setSelected(false);
        }
    }

    private void bindText(final Label label, final Control control) {
        label.textProperty().bind(this.viewModel.positionProperty(control)
                .map(position -> ControlTexts.value(control, position.doubleValue())));
    }

    /// Lights the lamp of the step that is played.
    void showStep() {
        final var step = this.viewModel.sequencerStep();
        if (step != this.shown) {
            for (var lamp = 0; lamp < this.lamps.size(); lamp++) {
                this.lamps.get(lamp).pseudoClassStateChanged(LIT, lamp == step);
            }
            this.shown = step;
        }
    }

    @FXML
    private void handleClear() {
        this.viewModel.clearSequence();
    }
}
