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
import name.ulbricht.vco2.patch.PatchFormat;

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
    void startsWithASoundForTheKeys() {
        assertEquals(Sound.OXYGENE_LEAD.patch(), this.main.getPatch());
        assertEquals("Oxygène 4 – Lead", this.sounds.nameProperty().get());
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
        assertEquals(Sound.BASIC.patch(), this.main.getPatch());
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
        assertEquals(Sound.BASIC.patch(), this.main.getPatch());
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

        this.sounds.load(Sound.OXYGENE_WAVES);
        assertEquals(Optional.of(Sound.OXYGENE_WAVES), this.sounds.librarySoundProperty().get());
        this.sounds.openRecent(file);
        assertEquals(patch, this.main.getPatch());
        assertEquals("mine", this.sounds.nameProperty().get());

        // now the file is known
        this.main.positionProperty(Control.VCF_RING).set(0.1);
        assertTrue(this.sounds.save());
        this.sounds.load(Sound.OXYGENE_WAVES);
        this.dialogs.choose(file);
        this.sounds.open();
        assertEquals(0.1, this.main.getPatch().get(Control.VCF_RING));
        assertEquals(List.of(), this.dialogs.errors());
    }

    @Test
    void aSoundReplacesOnlyTheChosenDevice() {
        this.main.positionProperty(Control.DEVICE_LEVEL).set(0.4);
        this.dialogs.answer(Dialogs.Answer.DISCARD);
        this.sounds.load(Sound.CHASE);
        this.main.chooseDevice(1);
        this.main.positionProperty(Control.DEVICE_LEVEL).set(0.4);
        this.sounds.load(Sound.OXYGENE_STRINGS);
        final var piece = this.main.getPiece();
        assertEquals(Sound.CHASE.piece().device(0), piece.device(0));
        assertEquals(Sound.OXYGENE_STRINGS.patch().with(Control.DEVICE_LEVEL, 0.4), piece.device(1).patch());
        assertEquals(Sound.OXYGENE_STRINGS.title(), piece.device(1).name());
        assertEquals(Sound.CHASE.title() + "*", this.sounds.nameProperty().get());
        assertEquals(Optional.of(Sound.OXYGENE_STRINGS), this.sounds.librarySoundProperty().get());
        this.main.chooseDevice(0);
        assertEquals(Optional.of(Sound.CHASE), this.sounds.librarySoundProperty().get());

        // another sound for the same device costs nothing, a changed one does
        this.main.chooseDevice(1);
        final var questions = this.dialogs.questions();
        this.sounds.load(Sound.BASIC);
        assertEquals(questions, this.dialogs.questions());
        this.main.positionProperty(Control.VCF_RING).set(0.9);
        this.dialogs.answer(Dialogs.Answer.CANCEL);
        assertFalse(this.sounds.load(Sound.WIND));
        assertEquals(questions + 1, this.dialogs.questions());
        assertFalse(this.sounds.load(Sound.EQUINOXE));
        assertEquals(Sound.CHASE.piece().device(0), this.main.getPiece().device(0));
    }

    /// Whoever tries out the library does not hear the rest of the piece before.
    @Test
    void aSoundReplacesAnUnchangedPieceOfTheLibrary() {
        this.sounds.load(Sound.CHASE);
        this.main.chooseDevice(1);
        this.sounds.load(Sound.POPCORN);
        assertEquals(Sound.POPCORN.piece(), this.main.getPiece());
        assertEquals(0, this.main.getDevice());
        assertEquals(Sound.POPCORN.title(), this.sounds.nameProperty().get());
        assertEquals(Optional.of(Sound.POPCORN), this.sounds.librarySoundProperty().get());
        this.sounds.load(Sound.EQUINOXE);
        assertEquals(0, this.dialogs.questions());

        // a free device takes the sound without a loss
        this.sounds.load(Sound.CHASE);
        this.main.chooseDevice(3);
        this.sounds.load(Sound.POPCORN);
        assertEquals(Sound.CHASE.piece().device(0), this.main.getPiece().device(0));
        assertEquals(Sound.POPCORN.title(), this.main.getPiece().device(3).name());
    }

    /// It keeps the tempo of the piece it joins.
    @Test
    void aSequenceJoinsAPiece() {
        this.main.chooseDevice(1);
        this.sounds.load(Sound.SEQUENCER_BASS);
        final var piece = this.main.getPiece();
        assertEquals(Sound.OXYGENE_LEAD.patch(), piece.device(0).patch());
        assertEquals(Sound.SEQUENCER_BASS.patch(), piece.device(1).patch());
        assertEquals(Sound.OXYGENE_LEAD.piece().common(), piece.common());
        assertEquals(0, this.dialogs.questions());
    }

    @Test
    void aSoundForTheKeysEndsTheSequence() throws Exception {
        this.main.chooseDevice(1);
        this.sounds.load(Sound.SEQUENCER_BASS);
        this.sounds.load(Sound.POPCORN);
        assertEquals(Sound.POPCORN.patch(), this.main.getPatch());

        // a file does not say what plays it
        final var file = this.folder.resolve("popcorn.vco2");
        this.dialogs.choose(file);
        this.sounds.saveDevice();
        this.sounds.load(Sound.SEQUENCER_BASS);
        this.sounds.openRecent(file);
        assertEquals(Sound.POPCORN.patch().with(Control.DEVICE_SEQUENCED, 1), this.main.getPatch());
    }

    @Test
    void aSequenceAloneBringsItsTempo() {
        this.sounds.load(Sound.SEQUENCER_BASS);
        assertEquals(Sound.SEQUENCER_BASS.piece(), this.main.getPiece());
        this.sounds.load(Sound.CHASE);
        this.sounds.load(Sound.PULSTAR);
        assertEquals(Sound.PULSTAR.piece(), this.main.getPiece());
    }

    /// It does not matter whether a sound is loaded before or after the start.
    @Test
    void whileTheSequencersRunEverySoundPlays() {
        this.main.runningProperty().set(true);
        for (final var sound : Sound.values()) {
            this.sounds.load(sound);
            final var piece = this.main.getPiece();
            assertTrue(piece.get(0, Control.RHYTHM_ON) > 0.5 || piece.devices().stream().anyMatch(device ->
                    device.isOn() && (device.patch().get(Control.DEVICE_SEQUENCED) > 0.5
                            || !device.held().isEmpty())), sound.title());
            assertFalse(this.sounds.dirtyProperty().get(), sound.title());
        }
        this.sounds.reset();
        assertEquals(1, this.main.getPatch().get(Control.DEVICE_SEQUENCED));
        assertEquals(0, this.dialogs.questions());
    }

    /// An accompaniment that runs leaves the keys to the new sound.
    @Test
    void aSoundBesideARunningOneKeepsItsKeys() {
        this.sounds.load(Sound.CHASE);
        this.main.runningProperty().set(true);
        this.main.chooseDevice(3);
        this.sounds.load(Sound.OXYGENE_LEAD);
        assertEquals(0, this.main.getPatch().get(Control.DEVICE_SEQUENCED));
    }

    @Test
    void withoutTheStartTheKeysPlay() {
        this.sounds.load(Sound.OXYGENE_LEAD);
        assertEquals(0, this.main.getPatch().get(Control.DEVICE_SEQUENCED));
    }

    /// Loading one sound after the other asks nothing.
    @Test
    void theLibraryIsTriedOutWithoutQuestions() {
        for (final var sound : Sound.values()) {
            this.sounds.load(sound);
            assertFalse(this.sounds.dirtyProperty().get(), this.sounds.nameProperty().get());
        }
        assertEquals(0, this.dialogs.questions());
    }

    /// Two sounds are no longer the first one.
    @Test
    void theSecondSoundMakesANewPiece() {
        this.main.chooseDevice(1);
        this.sounds.load(Sound.WIND);
        assertEquals("New Piece*", this.sounds.nameProperty().get());
        assertEquals(Sound.OXYGENE_LEAD.patch(), this.main.getPiece().device(0).patch());
        assertEquals(0, this.dialogs.questions());
    }

    @Test
    void aDeviceIsSavedAsASound() throws Exception {
        this.main.chooseDevice(1);
        this.sounds.load(Sound.WIND);
        final var file = this.folder.resolve("wind.vco2");
        this.dialogs.choose(file);
        this.sounds.saveDevice();
        assertTrue(this.sounds.dirtyProperty().get(), "the piece is not saved");
        try (var input = Files.newInputStream(file)) {
            assertEquals(Sound.WIND.patch(), PatchFormat.read(input));
        }

        this.main.chooseDevice(2);
        this.sounds.openRecent(file);
        assertEquals(Sound.WIND.patch(), this.main.getPatch());
        assertEquals("wind", this.main.getPiece().device(2).name());

        // the file of the sound must not be overwritten with the piece
        this.dialogs.choose(this.folder.resolve("piece.vco2"));
        assertTrue(this.sounds.save());
        try (var input = Files.newInputStream(file)) {
            assertEquals(Sound.WIND.patch(), PatchFormat.read(input));
        }
        final var piece = this.main.getPiece();
        this.sounds.load(Sound.CHASE);
        this.sounds.openRecent(this.folder.resolve("piece.vco2"));
        assertEquals(piece, this.main.getPiece());
    }

    @Test
    void aSoundInTheFileOfThePieceLeavesThePieceUnsaved() throws Exception {
        this.sounds.load(Sound.CHASE);
        final var file = this.folder.resolve("chase.vco2");
        this.dialogs.choose(file);
        this.sounds.save();
        assertFalse(this.sounds.dirtyProperty().get());
        this.sounds.saveDevice();
        assertTrue(this.sounds.dirtyProperty().get());
        assertFalse(this.sounds.confirmClose());

        // the piece asks for a file again
        final var other = this.folder.resolve("other.vco2");
        this.dialogs.choose(other);
        assertTrue(this.sounds.save());
        assertFalse(this.sounds.dirtyProperty().get());
        try (var input = Files.newInputStream(other)) {
            assertEquals(this.main.getPiece(), PatchFormat.read(input));
        }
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
