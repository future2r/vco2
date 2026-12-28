package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.lesson.Lesson;
import name.ulbricht.vco2.lesson.LessonStep;

/// The introduction: explains a step and what to try out. It takes no room while the introduction is closed.
public final class LessonPane extends VBox {

    @FXML
    private ComboBox<Lesson> lessonBox;
    @FXML
    private Label positionLabel;
    @FXML
    private ScrollPane textPane;
    @FXML
    private Label topicLabel;
    @FXML
    private Label taskLabel;
    @FXML
    private Label resultLabel;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;

    private LessonViewModel viewModel;

    /// Whether the box shows a step, instead of being used to choose a lesson.
    private boolean showing;

    /// Creates an introduction that is not connected.
    public LessonPane() {
        Fxml.loadInto(this);
        this.lessonBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(final Lesson lesson) {
                return lesson == null ? ""
                        : Messages.format("lessons.entry", lesson.ordinal() + 1, lesson.title());
            }

            @Override
            public Lesson fromString(final String text) {
                throw new UnsupportedOperationException("The box is not editable");
            }
        });
        this.lessonBox.getItems().setAll(Lesson.values());
    }

    /// Connects the introduction. This is done once.
    ///
    /// @param newViewModel the state of the introduction
    void connect(final LessonViewModel newViewModel) {
        this.viewModel = newViewModel;
        newViewModel.stepProperty().subscribe(this::show);
    }

    private void show(final Optional<LessonStep> step) {
        setVisible(step.isPresent());
        setManaged(step.isPresent());
        step.ifPresent(this::showTexts);
    }

    private void showTexts(final LessonStep step) {
        select(step.lesson());
        this.positionLabel.setText(Messages.format("lessons.position", step.index() + 1, step.lesson().size()));
        this.topicLabel.setText(step.topic());
        this.taskLabel.setText(step.task());
        this.resultLabel.setText(step.result());
        this.textPane.setVvalue(0);
        this.previousButton.setDisable(step.previous().isEmpty());
        this.nextButton.setDisable(step.next().isEmpty());
    }

    private void select(final Lesson lesson) {
        this.showing = true;
        try {
            this.lessonBox.setValue(lesson);
        } finally {
            this.showing = false;
        }
    }

    @FXML
    private void handleLesson() {
        final var shown = this.viewModel.stepProperty().get();
        if (!this.showing && shown.isPresent() && !this.viewModel.show(this.lessonBox.getValue().first())) {
            select(shown.get().lesson());
        }
    }

    @FXML
    private void handlePrevious() {
        this.viewModel.previous();
    }

    @FXML
    private void handleRestart() {
        this.viewModel.restart();
    }

    @FXML
    private void handleNext() {
        this.viewModel.next();
    }

    @FXML
    private void handleClose() {
        this.viewModel.close();
    }
}
