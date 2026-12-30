package name.ulbricht.vco2.lesson;

import java.util.Optional;
import java.util.Set;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Piece;

/// A step of a lesson: it explains something and lets the user try it out.
///
/// @param lesson the lesson
/// @param index  the position in the lesson, from 0
public record LessonStep(Lesson lesson, int index) {

    /// Checks that the lesson has this step.
    ///
    /// @param lesson the lesson
    /// @param index  the position in the lesson, from 0
    /// @throws IndexOutOfBoundsException if the lesson has no such step
    public LessonStep {
        lesson.exercise(index);
    }

    /// {@return the piece to start with}
    public Piece start() {
        return Sound.complete(this.lesson.exercise(this.index).start(), this.lesson.title());
    }

    /// {@return the controls to move}
    public Set<Control> controls() {
        return this.lesson.exercise(this.index).controls();
    }

    /// {@return the jacks to use}
    public Set<Jack> jacks() {
        return this.lesson.exercise(this.index).jacks();
    }

    /// {@return the controls and jacks to mark}
    public Marks marks() {
        return new Marks(controls(), jacks());
    }

    /// {@return whether the sequencer plays, instead of the keyboard}
    public boolean isSequenced() {
        return this.lesson.exercise(this.index).sequenced();
    }

    /// {@return what the step is about, in the language of the user}
    public String topic() {
        return text("topic");
    }

    /// {@return what to do, in the language of the user}
    public String task() {
        return text("task");
    }

    /// {@return what is heard then, in the language of the user}
    public String result() {
        return text("result");
    }

    private String text(final String kind) {
        return Messages.format("lesson." + this.lesson + "." + (this.index + 1) + "." + kind);
    }

    /// {@return the step after this one, which may belong to the next lesson; empty after the last one}
    public Optional<LessonStep> next() {
        if (this.index + 1 < this.lesson.size()) {
            return Optional.of(new LessonStep(this.lesson, this.index + 1));
        }
        final var lessons = Lesson.values();
        final var following = this.lesson.ordinal() + 1;
        return following < lessons.length ? Optional.of(lessons[following].first()) : Optional.empty();
    }

    /// {@return the step before this one, which may belong to the previous lesson; empty before the first one}
    public Optional<LessonStep> previous() {
        if (this.index > 0) {
            return Optional.of(new LessonStep(this.lesson, this.index - 1));
        }
        if (this.lesson.ordinal() == 0) {
            return Optional.empty();
        }
        final var preceding = Lesson.values()[this.lesson.ordinal() - 1];
        return Optional.of(new LessonStep(preceding, preceding.size() - 1));
    }
}
