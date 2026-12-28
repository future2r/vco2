package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.lesson.Lesson;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Walks through the introduction.
class LessonViewModelTest {

    private static final LessonStep LAST = new LessonStep(Lesson.OWN_SOUND, Lesson.OWN_SOUND.size() - 1);

    @TempDir
    private Path folder;

    private final TestDialogs dialogs = new TestDialogs();
    private final MainViewModel main = new MainViewModel(new Engine(), this.dialogs);
    private final LessonViewModel lessons = this.main.lessons();

    @Test
    void everyStepLoadsItsPatch() {
        assertEquals(Optional.empty(), this.lessons.stepProperty().get());
        this.lessons.open();
        final var first = Lesson.SIGNAL_PATH.first();
        assertStep(first);
        assertEquals(first.lesson().title(), this.main.sounds().nameProperty().get());
        this.lessons.next();
        assertStep(first.next().orElseThrow());
        this.lessons.previous();
        this.lessons.previous();
        assertStep(first);
    }

    @Test
    void exercisesAreDroppedWithoutAQuestion() {
        this.lessons.open();
        change();
        this.lessons.restart();
        assertStep(Lesson.SIGNAL_PATH.first());
        change();
        this.lessons.next();
        assertEquals(0, this.dialogs.questions());
    }

    @Test
    void theUsersOwnSoundIsNotDroppedWithoutAQuestion() {
        change();
        this.lessons.open();
        assertEquals(Optional.empty(), this.lessons.stepProperty().get());
        assertEquals(1, this.dialogs.questions());

        this.dialogs.answer(Dialogs.Answer.DISCARD);
        this.lessons.open();
        assertTrue(this.lessons.show(LAST));
        this.dialogs.answer(Dialogs.Answer.CANCEL);
        change();
        this.lessons.previous();
        assertEquals(Optional.of(LAST), this.lessons.stepProperty().get());
        assertEquals(0.9, this.main.getPatch().get(Control.VCF_RING));
    }

    /// A saved exercise is a sound of the user, and so is one from the library.
    @Test
    void whatReplacesAnExerciseIsProtectedAgain() {
        this.lessons.open();
        this.dialogs.choose(this.folder.resolve("mine.vco2"));
        assertTrue(this.main.sounds().save());
        change();
        assertFalse(this.lessons.show(LAST));

        this.dialogs.answer(Dialogs.Answer.DISCARD);
        this.main.sounds().load(Sound.BASIC);
        this.dialogs.answer(Dialogs.Answer.CANCEL);
        change();
        assertFalse(this.lessons.show(LAST));
    }

    @Test
    void theIntroductionContinuesWhereItWasClosed() {
        this.lessons.open();
        this.lessons.next();
        final var step = this.lessons.stepProperty().get();
        this.lessons.close();
        assertEquals(Optional.empty(), this.lessons.stepProperty().get());
        this.lessons.open();
        assertEquals(step, this.lessons.stepProperty().get());
        // it is open already
        change();
        this.lessons.open();
        assertEquals(0.9, this.main.getPatch().get(Control.VCF_RING));
    }

    @Test
    void whatIsChangedAfterClosingIsProtected() {
        this.lessons.open();
        this.lessons.close();
        change();
        this.lessons.open();
        assertEquals(1, this.dialogs.questions());
        assertEquals(Optional.empty(), this.lessons.stepProperty().get());
        assertEquals(0.9, this.main.getPatch().get(Control.VCF_RING));
    }

    private void change() {
        this.main.positionProperty(Control.VCF_RING).set(0.9);
    }

    private void assertStep(final LessonStep step) {
        assertEquals(Optional.of(step), this.lessons.stepProperty().get());
        assertEquals(step.start(), this.main.getPatch());
    }
}
