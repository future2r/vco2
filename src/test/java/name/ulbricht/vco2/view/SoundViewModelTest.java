package name.ulbricht.vco2.view;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundViewModelTest {

    private static Locale defaultLocale;

    @TempDir
    private Path folder;

    private final TestDialogs dialogs = new TestDialogs();
    private final MainViewModel main = new MainViewModel(new Engine(), this.dialogs);
    private final SoundViewModel sounds = this.main.sounds();

    @BeforeAll
    static void useEnglish() {
        defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
    }

    @AfterAll
    static void restoreLocale() {
        Locale.setDefault(defaultLocale);
    }

    @Test
    void startsWithTheFirstSound() {
        assertEquals(Sound.OXYGENE_LEAD.load(), this.main.getPatch());
        assertEquals("Oxygène 4 – Lead", this.sounds.nameProperty().get());
    }

    @Test
    void theSoundsFollowEachOtherInACircle() {
        this.sounds.previous();
        assertEquals(Sound.SYNTHETIC_DRUM.load(), this.main.getPatch());
        this.sounds.next();
        this.sounds.next();
        assertEquals("Oxygène 6 – Waves", this.sounds.nameProperty().get());
        assertEquals(0, this.dialogs.questions());
    }

    @Test
    void changesAreMarkedUntilTheyAreTakenBack() {
        final var position = this.main.positionProperty(Control.VCF_RING);
        final var before = position.get();
        position.set(0.9);
        assertEquals("Oxygène 4 – Lead*", this.sounds.nameProperty().get());
        position.set(before);
        assertFalse(this.sounds.dirtyProperty().get());
        this.main.choose(Jack.HOLD);
        this.main.choose(Jack.VCF_FM_IN_1);
        assertTrue(this.sounds.dirtyProperty().get());
        this.main.unplugAll();
        assertFalse(this.sounds.dirtyProperty().get());
    }

    @Test
    void changesAreNotLostWithoutAQuestion() {
        this.main.positionProperty(Control.VCF_RING).set(0.9);
        assertFalse(this.sounds.load(Sound.BASIC));
        assertEquals(0.9, this.main.getPatch().get(Control.VCF_RING));
        this.dialogs.answer(Dialogs.Answer.DISCARD);
        assertTrue(this.sounds.load(Sound.BASIC));
        assertEquals(Sound.BASIC.load(), this.main.getPatch());
        assertEquals(2, this.dialogs.questions());
    }

    @Test
    void aResetLeavesTheBasicSound() {
        this.sounds.load(Sound.TRILL);
        this.main.positionProperty(Control.VCF_RING).set(0.9);
        this.sounds.reset();
        assertEquals(0.9, this.main.getPatch().get(Control.VCF_RING));
        this.dialogs.answer(Dialogs.Answer.DISCARD);
        this.sounds.reset();
        assertEquals(Sound.BASIC.load(), this.main.getPatch());
        assertEquals(Map.of(), this.main.cablesProperty().get());
        assertFalse(this.sounds.dirtyProperty().get());
    }

    @Test
    void aSavedSoundCanBeOpened() {
        this.main.positionProperty(Control.VCF_RING).set(0.9);
        final var patch = this.main.getPatch();
        this.dialogs.choose(this.folder.resolve("mine"));
        assertTrue(this.sounds.save());
        final var file = this.folder.resolve("mine.vco2");
        assertTrue(Files.exists(file));
        assertEquals("mine", this.sounds.nameProperty().get());
        assertEquals(Optional.empty(), this.sounds.librarySoundProperty().get());
        assertEquals(List.of(file), this.sounds.getRecentFiles());

        this.sounds.next();
        assertEquals(Optional.of(Sound.OXYGENE_WAVES), this.sounds.librarySoundProperty().get());
        this.sounds.openRecent(file);
        assertEquals(patch, this.main.getPatch());
        assertEquals("mine", this.sounds.nameProperty().get());

        // now the file is known
        this.main.positionProperty(Control.VCF_RING).set(0.1);
        assertTrue(this.sounds.save());
        this.sounds.next();
        this.dialogs.choose(file);
        this.sounds.open();
        assertEquals(0.1, this.main.getPatch().get(Control.VCF_RING));
        assertEquals(List.of(), this.dialogs.errors());
    }

    @Test
    void aDamagedFileLeavesTheSound() throws Exception {
        final var file = Files.writeString(this.folder.resolve("x.vco2"), "vco2.format=1\ncontrol.WARP=1\n");
        this.dialogs.choose(file);
        final var patch = this.main.getPatch();
        this.sounds.open();
        assertEquals(List.of("The file “x.vco2” cannot be opened: Unknown entry “control.WARP”."),
                this.dialogs.errors());
        assertEquals(patch, this.main.getPatch());
    }

    @Test
    void aMissingFileIsForgotten() {
        final var file = this.folder.resolve("gone.vco2");
        this.sounds.setRecentFiles(List.of(file));
        this.sounds.openRecent(file);
        assertEquals(1, this.dialogs.errors().size());
        assertEquals(List.of(), this.sounds.getRecentFiles());
    }

    @Test
    void aFailedSaveIsReported() {
        this.dialogs.choose(this.folder.resolve("missing").resolve("x.vco2"));
        assertFalse(this.sounds.saveAs());
        assertEquals(1, this.dialogs.errors().size());
    }
}
