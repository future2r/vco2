package name.ulbricht.vco2.view;

import java.util.List;
import java.util.Optional;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.library.Sound;

/// The explanation of the loaded sound of the library. It follows the sound and is never open together with the
/// introduction.
public final class ExplanationViewModel {

    private final LessonViewModel lessons;
    private final ReadOnlyBooleanWrapper available = new ReadOnlyBooleanWrapper(this, "available");
    private final ReadOnlyObjectWrapper<Optional<Point>> point =
            new ReadOnlyObjectWrapper<>(this, "point", Optional.empty());

    private List<Point> points = List.of();

    /// Whether the user wants to see explanations, even while none is available.
    private boolean wanted;

    /// Creates a closed explanation.
    ///
    /// @param sounds  loads the sounds
    /// @param lessons the introduction, which takes the same place
    ExplanationViewModel(final SoundViewModel sounds, final LessonViewModel lessons) {
        this.lessons = lessons;
        sounds.librarySoundProperty().subscribe(this::explain);
        lessons.stepProperty().subscribe(step -> {
            if (step.isPresent()) {
                close();
            }
        });
    }

    private void explain(final Optional<Sound> sound) {
        this.points = sound.map(Sound::points).orElse(List.of());
        this.available.set(!this.points.isEmpty());
        showFirst();
    }

    private void showFirst() {
        this.point.set(this.wanted ? this.points.stream().findFirst() : Optional.empty());
    }

    /// Whether the loaded sound has an explanation.
    ///
    /// @return the property
    public ReadOnlyBooleanProperty availableProperty() {
        return this.available.getReadOnlyProperty();
    }

    /// The chosen point of the explanation, or empty while no explanation is shown.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Optional<Point>> pointProperty() {
        return this.point.getReadOnlyProperty();
    }

    /// Shows the explanation with its first point, in place of the introduction.
    public void open() {
        this.lessons.close();
        this.wanted = true;
        showFirst();
    }

    /// Closes the explanation, for the following sounds as well.
    public void close() {
        this.wanted = false;
        showFirst();
    }

    /// Chooses a point of the open explanation.
    ///
    /// @param chosen the point
    public void choose(final Point chosen) {
        this.point.set(Optional.of(chosen));
    }
}
