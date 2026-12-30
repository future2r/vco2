package name.ulbricht.vco2.view;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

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
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Contents;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.PatchFormat;
import name.ulbricht.vco2.patch.PatchFormatException;
import name.ulbricht.vco2.patch.Piece;
import name.ulbricht.vco2.settings.Settings;

/// Where the piece comes from, the library, a file or the introduction, and the commands that load and save it.
///
/// A piece from the library or a file replaces everything, a sound only the chosen device. As long as nothing else is
/// in the piece, or it is an unchanged one of the library, a sound begins a new one.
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
    private Sound sound = Sound.OXYGENE_LEAD;

    /// For every device the sound of the library it comes from.
    private final List<Optional<Sound>> sources = new ArrayList<>(Collections.nCopies(Piece.DEVICES, Optional.empty()));

    /// For every device what was loaded last.
    private final List<Patch> loadedPatches = new ArrayList<>(Collections.nCopies(Piece.DEVICES, Patch.INITIAL));

    private String title = "";

    /// Whether the title is that of a sound. It does not fit any more when a second one joins.
    private boolean single;
    private Optional<Path> file = Optional.empty();

    /// Whether the changes of the piece may be dropped without a question.
    private boolean disposable;

    /// The piece without unsaved changes, or empty if it exists nowhere else.
    private Optional<Piece> savedPiece = Optional.empty();

    /// Loads a sound to begin with.
    ///
    /// @param main    holds the piece
    /// @param dialogs asks the user
    SoundViewModel(final MainViewModel main, final Dialogs dialogs) {
        this.main = main;
        this.dialogs = dialogs;
        begin(this.sound);
        main.pieceProperty().subscribe(this::update);
        main.deviceProperty().subscribe(this::update);
    }

    /// The name of the piece, with a star if there are unsaved changes.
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

    /// The sound of the library that the chosen device comes from, with or without changes; empty for a file or an
    /// exercise.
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

    /// Loads a sound or a piece of the library, after asking whether to save the changes that would be lost.
    ///
    /// @param chosen the sound
    /// @return `true` if loaded
    public boolean load(final Sound chosen) {
        final boolean loaded;
        if (chosen.isPiece()) {
            loaded = confirmClose();
            if (loaded) {
                show(chosen.piece(), chosen.title(), Optional.empty(), Optional.of(chosen));
            }
        } else {
            loaded = confirmReplace();
            if (loaded) {
                insert(chosen.title(), chosen.piece(), Optional.of(chosen));
            }
        }
        if (loaded) {
            this.sound = chosen;
        }
        return loaded;
    }

    /// Loads the piece of a step of the introduction, after asking whether to save the changes. What was changed in an
    /// exercise is dropped without a question, unless its result is worth keeping.
    ///
    /// @param step the step
    /// @return `true` if loaded
    boolean load(final LessonStep step) {
        if (!this.disposable && !confirmClose()) {
            return false;
        }
        show(step.start(), step.lesson().title(), Optional.empty(), Optional.empty());
        if (!step.places().contains(Place.DEVICE)) {
            this.main.chooseDevice(step.device());
        }
        this.disposable = !step.isKept();
        return true;
    }

    /// Protects the changes of an exercise from now on, because the user has left the introduction.
    void leaveExercise() {
        this.disposable = false;
    }

    /// Begins a new piece, after asking whether to save the changes. It consists of the basic sound, because the
    /// initial patch cannot be heard.
    public void reset() {
        if (confirmClose()) {
            begin(Sound.BASIC);
        }
    }

    private void begin(final Sound first) {
        this.sound = first;
        begin(first.piece(), first.title(), Optional.of(first));
    }

    private void begin(final Piece piece, final String name, final Optional<Sound> source) {
        show(piece, name, Optional.empty(), source);
        this.single = true;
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

    /// Lets the user choose a file and opens it, after asking whether to save the changes that would be lost.
    public void open() {
        this.dialogs.chooseFileToOpen().ifPresent(this::openRecent);
    }

    /// Opens a file, after asking whether to save the changes that would be lost.
    ///
    /// @param path the file
    public void openRecent(final Path path) {
        try (var input = Files.newInputStream(path)) {
            final var name = FileNames.plain(path, EXTENSION);
            switch (PatchFormat.read(input)) {
                case final Piece piece -> {
                    if (!confirmClose()) {
                        return;
                    }
                    show(piece, name, Optional.of(path), Optional.empty());
                }
                case final Patch patch -> {
                    if (!confirmReplace()) {
                        return;
                    }
                    insert(name, Piece.of(patch), Optional.empty());
                }
            }
            remember(path);
        } catch (final PatchFormatException e) {
            this.dialogs.showError(Messages.format("file.formatError", path.getFileName(),
                    Messages.format("format." + e.problem(), e.entry())));
        } catch (final IOException e) {
            this.recentFiles.remove(path);
            this.dialogs.showError(Messages.format("file.readError", path.getFileName(), e.toString()));
        }
    }

    /// Saves the piece in its file; without one, the user chooses it.
    ///
    /// @return `true` if saved
    public boolean save() {
        return this.file.isPresent() ? write(this.file.get()) : saveAs();
    }

    /// Lets the user choose a file and saves the piece in it.
    ///
    /// @return `true` if saved
    public boolean saveAs() {
        return chooseFile(plainName()).filter(this::write).isPresent();
    }

    /// Lets the user choose a file and saves only the chosen device in it, as a sound for other pieces.
    public void saveDevice() {
        final var device = this.main.getPiece().device(this.main.getDevice());
        chooseFile(device.name()).filter(path -> write(path, device.patch())).ifPresent(path -> {
            remember(path);
            if (this.file.filter(own -> isSame(own, path)).isPresent()) {
                // the sound has replaced the piece
                this.file = Optional.empty();
                this.savedPiece = Optional.empty();
                update();
            }
        });
    }

    private static boolean isSame(final Path first, final Path second) {
        try {
            return Files.isSameFile(first, second);
        } catch (IOException _) {
            // one of them does not exist
            return false;
        }
    }

    private Optional<Path> chooseFile(final String name) {
        return this.dialogs.chooseFileToSave(FileNames.suggest(name, EXTENSION))
                .map(path -> FileNames.extend(path, EXTENSION));
    }

    /// Asks whether to save unsaved changes before the piece is replaced.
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

    /// Asks whether to save before a sound replaces the chosen device. Without changes of its own, nothing is lost.
    private boolean confirmReplace() {
        final var device = this.main.getDevice();
        final var changed = !this.main.getPatch().at(Patch.INITIAL)
                .equals(this.loadedPatches.get(device).at(Patch.INITIAL));
        return !changed && !isAlone(device) || confirmClose();
    }

    /// Finds out whether the other devices are still waiting for a sound.
    private boolean isAlone(final int number) {
        final var spare = Sound.spare().patch();
        final var piece = this.main.getPiece();
        return IntStream.range(0, Piece.DEVICES).filter(other -> other != number).mapToObj(piece::device)
                .allMatch(device -> device.patch().equals(spare) && device.held().isEmpty());
    }

    /// Finds out whether a sound would replace a device of a piece of the library that is as it was loaded. Then the
    /// user is trying out the library and does not want to hear the rest of the piece.
    private boolean isTryingOut() {
        final var piece = this.main.getPiece();
        return !this.dirty.get() && piece.device(this.main.getDevice()).isOn()
                && piece.devices().stream().filter(Device::isOn).count() > 1
                && this.sources.stream().allMatch(source -> source.filter(Sound::isPiece).isPresent());
    }

    /// Changes something that is not worth a question whether to save it.
    ///
    /// @param change what to do
    void keepClean(final Runnable change) {
        final var clean = !this.dirty.get();
        change.run();
        if (clean) {
            this.savedPiece = Optional.of(this.main.getPiece());
            update();
        }
    }

    private boolean write(final Path path) {
        final var piece = this.main.getPiece();
        if (!write(path, piece)) {
            return false;
        }
        this.title = FileNames.plain(path, EXTENSION);
        this.single = false;
        this.file = Optional.of(path);
        Collections.fill(this.sources, Optional.empty());
        noteLoaded(piece);
        this.disposable = false;
        this.savedPiece = Optional.of(piece);
        remember(path);
        update();
        return true;
    }

    private boolean write(final Path path, final Contents contents) {
        try {
            writeSafely(path, contents);
            return true;
        } catch (final IOException e) {
            this.dialogs.showError(Messages.format("file.writeError", path.getFileName(), e.toString()));
            return false;
        }
    }

    /// Writes a new file next to the target first and then puts it in the target's place, so that a failed save leaves
    /// the file as it was.
    private static void writeSafely(final Path path, final Contents contents) throws IOException {
        final var temporary = Files.createTempFile(path.toAbsolutePath().getParent(), "." + path.getFileName(), ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                PatchFormat.write(contents, output);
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

    private void show(final Piece piece, final String newTitle, final Optional<Path> newFile,
            final Optional<Sound> source) {
        // whoever follows the source below must see the first device of the new piece
        this.main.chooseDevice(0);
        this.title = newTitle;
        this.single = false;
        this.file = newFile;
        this.disposable = false;
        this.savedPiece = Optional.of(piece);
        Collections.fill(this.sources, source);
        noteLoaded(piece);
        this.main.setPiece(piece);
        update();
    }

    private void noteLoaded(final Piece piece) {
        for (var number = 0; number < Piece.DEVICES; number++) {
            this.loadedPatches.set(number, piece.device(number).patch());
        }
    }

    /// Puts the first device of a piece in the chosen one, or begins a new piece with it. Only a new piece takes the
    /// tempo as well.
    private void insert(final String name, final Piece sound, final Optional<Sound> source) {
        if (isTryingOut()) {
            begin(Sound.complete(sound, name), name, source);
            return;
        }
        final var patch = sound.device(0).patch();
        final var number = this.main.getDevice();
        final var alone = isAlone(number);
        if (alone) {
            this.title = name;
            this.file = Optional.empty();
            this.disposable = false;
        } else if (this.single) {
            this.title = Messages.format("piece.untitled");
        }
        this.single = alone;
        this.sources.set(number, source);
        this.loadedPatches.set(number, patch);
        if (alone) {
            final var spare = Sound.spare();
            final var piece = new Piece(Collections.nCopies(Piece.DEVICES, spare), sound.common())
                    .with(number, new Device(name, patch));
            this.savedPiece = Optional.of(piece);
            this.main.setPiece(piece);
        } else {
            final var before = this.main.getPiece().device(number);
            final var placed = patch.at(before.patch());
            // the library knows whether the sequencer or the keys play a sound, a file does not
            this.main.setDevice(number, before.withName(name).withPatch(source.isPresent()
                    ? placed.with(Control.DEVICE_SEQUENCED, patch.get(Control.DEVICE_SEQUENCED)) : placed));
        }
        update();
    }

    private void remember(final Path path) {
        final var files = new ArrayList<>(this.recentFiles);
        files.remove(path);
        files.addFirst(path);
        this.recentFiles.setAll(files.subList(0, Math.min(files.size(), Settings.MAX_RECENT_FILES)));
    }

    /// Returns the name of the piece, without a star.
    String plainName() {
        return this.title;
    }

    private void update() {
        this.dirty.set(!this.savedPiece.equals(Optional.of(this.main.getPiece())));
        this.librarySound.set(this.sources.get(this.main.getDevice()));
        this.name.set(plainName() + (this.dirty.get() ? "*" : ""));
    }
}
