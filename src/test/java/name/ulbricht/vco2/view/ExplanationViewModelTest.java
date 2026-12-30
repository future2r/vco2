package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.lesson.Lesson;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Marks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExplanationViewModelTest {

    @TempDir
    private Path folder;

    private final TestDialogs dialogs = new TestDialogs();
    private final MainViewModel main = new MainViewModel(new Engine(), this.dialogs);
    private final ExplanationViewModel explanation = this.main.explanation();

    @Test
    void theExplanationFollowsTheSound() {
        this.main.sounds().load(Sound.POPCORN);
        assertTrue(this.explanation.availableProperty().get());
        assertClosed();

        this.explanation.open();
        assertPoint(Sound.POPCORN.points().getFirst());
        this.explanation.choose(Sound.POPCORN.points().getLast());
        assertPoint(Sound.POPCORN.points().getLast());

        this.main.sounds().load(Sound.I_FEEL_LOVE);
        assertPoint(Sound.I_FEEL_LOVE.points().getFirst());
        this.explanation.close();
        assertClosed();
        this.main.sounds().load(Sound.POPCORN);
        assertClosed();
    }

    @Test
    void theExplanationStaysWhileTheUserTurnsAControl() {
        this.main.sounds().load(Sound.POPCORN);
        this.explanation.open();
        this.explanation.choose(Sound.POPCORN.points().getLast());
        this.main.positionProperty(Control.VCF_RESONANCE).set(0.9);
        assertTrue(this.main.sounds().dirtyProperty().get());
        assertPoint(Sound.POPCORN.points().getLast());
    }

    @Test
    void aFileHasNoExplanation() {
        this.main.sounds().load(Sound.POPCORN);
        this.explanation.open();
        this.dialogs.choose(this.folder.resolve("mine.vco2"));
        assertTrue(this.main.sounds().save());
        assertFalse(this.explanation.availableProperty().get());
        assertClosed();

        // the user has not closed it
        this.main.sounds().load(Sound.POPCORN);
        assertPoint(Sound.POPCORN.points().getFirst());
    }

    @Test
    void theExplanationAndTheIntroductionReplaceEachOther() {
        this.main.sounds().load(Sound.POPCORN);
        this.explanation.open();
        this.main.lessons().open();
        assertFalse(this.explanation.availableProperty().get());
        assertEquals(Optional.empty(), this.explanation.pointProperty().get());
        assertEquals(Lesson.SIGNAL_PATH.first().marks(), this.main.marksProperty().get());

        this.main.sounds().load(Sound.POPCORN);
        assertEquals(Optional.empty(), this.explanation.pointProperty().get());
        this.explanation.open();
        assertEquals(Optional.empty(), this.main.lessons().stepProperty().get());
        assertPoint(Sound.POPCORN.points().getFirst());
    }

    private void assertPoint(final Point point) {
        assertEquals(Optional.of(point), this.explanation.pointProperty().get());
        assertEquals(point.marks(), this.main.marksProperty().get());
    }

    private void assertClosed() {
        assertEquals(Optional.empty(), this.explanation.pointProperty().get());
        assertEquals(Marks.NONE, this.main.marksProperty().get());
    }
}
