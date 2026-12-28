package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import name.ulbricht.vco2.lesson.Lesson;
import name.ulbricht.vco2.lesson.LessonStep;

/// Where the user is in the introduction. Every step starts with its own patch.
public final class LessonViewModel {

    private final SoundViewModel sounds;
    private final ReadOnlyObjectWrapper<Optional<LessonStep>> step =
            new ReadOnlyObjectWrapper<>(this, "step", Optional.empty());

    /// The step to continue with.
    private LessonStep last = Lesson.values()[0].first();

    /// Creates a closed introduction.
    ///
    /// @param sounds loads the patches
    LessonViewModel(final SoundViewModel sounds) {
        this.sounds = sounds;
    }

    /// The step that is shown, or empty while the introduction is closed.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Optional<LessonStep>> stepProperty() {
        return this.step.getReadOnlyProperty();
    }

    /// Opens the introduction where it was closed, unless it is open.
    public void open() {
        if (this.step.get().isEmpty()) {
            show(this.last);
        }
    }

    /// Closes the introduction. The patch stays as it is.
    public void close() {
        this.sounds.leaveExercise();
        this.step.set(Optional.empty());
    }

    /// Shows a step and loads its patch, after asking whether to save the changes of a sound that is not part of an
    /// exercise. If the user cancels, nothing changes.
    ///
    /// @param newStep the step
    /// @return `true` if shown
    public boolean show(final LessonStep newStep) {
        if (!this.sounds.load(newStep)) {
            return false;
        }
        this.last = newStep;
        this.step.set(Optional.of(newStep));
        return true;
    }

    /// Shows the next step, if there is one.
    public void next() {
        this.step.get().flatMap(LessonStep::next).ifPresent(this::show);
    }

    /// Shows the previous step, if there is one.
    public void previous() {
        this.step.get().flatMap(LessonStep::previous).ifPresent(this::show);
    }

    /// Loads the patch of the step again.
    public void restart() {
        this.step.get().ifPresent(this::show);
    }
}
