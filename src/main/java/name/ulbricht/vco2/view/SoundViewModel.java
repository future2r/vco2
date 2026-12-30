package name.ulbricht.vco2.view;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.PatchFormat;
import name.ulbricht.vco2.patch.PatchFormatException;
import name.ulbricht.vco2.settings.Settings;

/// Where the patch comes from, the library, a file or the introduction, and the commands that load and save it.
public final class SoundViewModel {

    /// The extension of the files, with its dot.
    static final String EXTENSION = ".vco2";

    private final MainViewModel main;
    private final Dialogs dialogs;
    private final ReadOnlyStringWrapper name = new ReadOnlyStringWrapper(this, "name", "");
    private final ReadOnlyBooleanWrapper dirty = new ReadOnlyBooleanWrapper(this, "dirty");
    private final ReadOnlyObjectWrapper<Optional<Sound>> librarySound = new ReadOnlyObjectWrapper<>(this,
            "librarySound", Optional.empty());
    private final ObservableList<Path> recentFiles = FXCollections.observableArrayList();

    /// The sound of the library that was loaded last.
    private Sound sound = Sound.values()[0];
    private Optional<Path> file = Optional.empty();

    /// The step of the introduction whose patch was loaded, until another one is loaded or it is saved.
    private Optional<LessonStep> exercise = Optional.empty();

    /// Whether the changes of the patch may be dropped without a question.
    private boolean disposable;
    private Patch savedPatch = Patch.INITIAL;

    /// Loads the first sound of the library.
    ///
    /// @param main    holds the patch
    /// @param dialogs asks the user
    SoundViewModel(final MainViewModel main, final Dialogs dialogs) {
        this.main = main;
        this.dialogs = dialogs;
        show(this.sound.load(), Optional.empty());
        main.patchProperty().subscribe(this::update);
    }

    /// The name of the sound or its file, with a star if there are unsaved changes.
    ///
    /// @return the property
    public ReadOnlyStringProperty nameProperty() {
        return this.name.getReadOnlyProperty();
    }

    /// Whether there are unsaved changes.
    ///
    /// @return the property
    public ReadOnlyBooleanProperty dirtyProperty() {
        return this.dirty.getReadOnlyProperty();
    }

    /// The sound of the library that the patch comes from, with or without changes; empty for a file or an exercise.
    ///
    /// @return the property
    public ReadOnlyObjectProperty<Optional<Sound>> librarySoundProperty() {
        return this.librarySound.getReadOnlyProperty();
    }

    /// The files opened or saved last, the most recent first.
    ///
    /// @return the observable list; the view only reads it
    public ObservableList<Path> getRecentFiles() {
        return this.recentFiles;
    }

    /// Replaces the recent files by the stored ones.
    ///
    /// @param files the files, the most recent first
    public void setRecentFiles(final List<Path> files) {
        this.recentFiles.setAll(files);
    }

    /// Loads a sound of the library, after asking whether to save the changes.
    ///
    /// @param chosen the sound
    /// @return `true` if loaded
    public boolean load(final Sound chosen) {
        if (!confirmClose()) {
            return false;
        }
        this.sound = chosen;
        show(chosen.load(), Optional.empty());
        return true;
    }

    /// Loads the patch of a step of the introduction, after asking whether to save the changes. What was changed in an
    /// exercise is dropped without a question, apart from the last step, whose result is worth keeping.
    ///
    /// @param step the step
    /// @return `true` if loaded
    boolean load(final LessonStep step) {
        if (!this.disposable && !confirmClose()) {
            return false;
        }
        show(step.start(), Optional.empty(), Optional.of(step));
        return true;
    }

    /// Protects the changes of an exercise from now on, because the user has left the introduction.
    void leaveExercise() {
        this.disposable = false;
    }

    /// Puts all controls back and pulls out all cables, after asking whether to save the changes. What remains is the
    /// basic sound, because the initial patch cannot be heard.
    public void reset() {
        load(Sound.BASIC);
    }

    /// Loads the sound of the library after the one loaded last.
    public void next() {
        step(1);
    }

    /// Loads the sound of the library before the one loaded last.
    public void previous() {
        step(-1);
    }

    private void step(final int distance) {
        final var sounds = Sound.values();
        load(sounds[Math.floorMod(this.sound.ordinal() + distance, sounds.length)]);
    }

    /// Lets the user choose a file and opens it, after asking whether to save the changes.
    public void open() {
        if (confirmClose()) {
            this.dialogs.chooseFileToOpen().ifPresent(this::read);
        }
    }

    /// Opens a recent file, after asking whether to save the changes.
    ///
    /// @param path the file
    public void openRecent(final Path path) {
        if (confirmClose()) {
            read(path);
        }
    }

    /// Saves the sound in its file; without one, the user chooses it.
    ///
    /// @return `true` if saved
    public boolean save() {
        return this.file.isPresent() ? write(this.file.get()) : saveAs();
    }

    /// Lets the user choose a file and saves the sound in it.
    ///
    /// @return `true` if saved
    public boolean saveAs() {
        return this.dialogs.chooseFileToSave(plainName() + EXTENSION).map(SoundViewModel::extend)
                .filter(this::write).isPresent();
    }

    private static Path extend(final Path path) {
        if (path.getFileName().toString().endsWith(EXTENSION)) {
            return path;
        }
        final var extended = path.resolveSibling(path.getFileName() + EXTENSION);
        // the dialog has not asked whether to replace a file with the longer name
        return Files.exists(extended) ? path : extended;
    }

    /// Asks whether to save unsaved changes before the sound is replaced.
    ///
    /// @return `true` if it may be replaced: it has no changes, they were saved, or the user discards them
    public boolean confirmClose() {
        if (!this.dirty.get()) {
            return true;
        }
        return switch (this.dialogs.askToSave(plainName())) {
            case SAVE -> save();
            case DISCARD -> true;
            case CANCEL -> false;
        };
    }

    private void read(final Path path) {
        try (var input = Files.newInputStream(path)) {
            show(PatchFormat.read(input), Optional.of(path));
            remember(path);
        } catch (final PatchFormatException e) {
            this.dialogs.showError(Messages.format("file.formatError", path.getFileName(),
                    Messages.format("format." + e.problem(), e.entry())));
        } catch (final IOException e) {
            this.recentFiles.remove(path);
            this.dialogs.showError(Messages.format("file.readError", path.getFileName(), e.toString()));
        }
    }

    private boolean write(final Path path) {
        final var patch = this.main.getPatch();
        try {
            writeSafely(path, patch);
        } catch (final IOException e) {
            this.dialogs.showError(Messages.format("file.writeError", path.getFileName(), e.toString()));
            return false;
        }
        this.file = Optional.of(path);
        this.exercise = Optional.empty();
        this.disposable = false;
        this.savedPatch = patch;
        remember(path);
        update();
        return true;
    }

    /// Writes a new file next to the target first and then puts it in the target's place, so that a failed save leaves
    /// the file as it was.
    private static void writeSafely(final Path path, final Patch patch) throws IOException {
        final var temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "." + path.getFileName(), ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                PatchFormat.write(patch, output);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException _) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private void show(final Patch patch, final Optional<Path> newFile) {
        show(patch, newFile, Optional.empty());
    }

    private void show(final Patch patch, final Optional<Path> newFile, final Optional<LessonStep> newExercise) {
        this.file = newFile;
        this.exercise = newExercise;
        this.disposable = newExercise.flatMap(LessonStep::next).isPresent();
        this.savedPatch = patch;
        this.main.setPatch(patch);
        update();
    }

    private void remember(final Path path) {
        final var files = new ArrayList<>(this.recentFiles);
        files.remove(path);
        files.addFirst(path);
        this.recentFiles.setAll(files.subList(0, Math.min(files.size(), Settings.MAX_RECENT_FILES)));
    }

    private String plainName() {
        final var plain = this.file.map(path -> path.getFileName().toString())
                .or(() -> this.exercise.map(step -> step.lesson().title())).orElseGet(this.sound::title);
        return plain.endsWith(EXTENSION) ? plain.substring(0, plain.length() - EXTENSION.length()) : plain;
    }

    private void update() {
        this.dirty.set(!this.main.getPatch().equals(this.savedPatch));
        this.librarySound.set(this.file.isPresent() || this.exercise.isPresent() ? Optional.empty()
                : Optional.of(this.sound));
        this.name.set(plainName() + (this.dirty.get() ? "*" : ""));
    }
}
