package name.ulbricht.vco2.lesson;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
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
        final var piece = exercise().start();
        final var several = piece.devices().stream().filter(Device::isOn).count() > 1;
        return Sound.complete(piece, number -> several
                ? Messages.format("lesson." + this.lesson + ".device." + (number + 1)) : this.lesson.title());
    }

    private Lesson.Exercise exercise() {
        return this.lesson.exercise(this.index);
    }

    /// {@return the number of the device the keys play, from 0}
    public int device() {
        return exercise().device();
    }

    /// {@return the controls to move, of all devices}
    public Set<Control> controls() {
        return exercise().marks().stream().flatMap(marks -> marks.controls().stream()).collect(Collectors.toSet());
    }

    /// {@return the jacks to use, of all devices}
    public Set<Jack> jacks() {
        return exercise().marks().stream().flatMap(marks -> marks.jacks().stream()).collect(Collectors.toSet());
    }

    /// Returns what to mark while a device is shown.
    ///
    /// @param number the number of the device from 0
    /// @return its controls and jacks, and the controls that all devices share
    public Marks marks(final int number) {
        final var own = exercise().marks().stream().filter(marks -> marks.device() == number).toList();
        return new Marks(number, exercise().marks().stream().flatMap(marks -> marks.controls().stream()
                .filter(control -> marks.device() == number || control.isCommon())).collect(Collectors.toSet()),
                own.stream().flatMap(marks -> marks.jacks().stream()).collect(Collectors.toSet()));
    }

    /// {@return what else to operate}
    public Set<Place> places() {
        return exercise().places();
    }

    /// {@return whether only the sequencer plays, instead of the keyboard}
    public boolean isSequenced() {
        return exercise().sequenced();
    }

    /// {@return whether the result is worth keeping: it is a sound or a piece of the user}
    public boolean isKept() {
        return this.index == this.lesson.size() - 1 && this.lesson.compareTo(Lesson.OWN_SOUND) >= 0;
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
