package name.ulbricht.vco2.view;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.Recording;

/// Records what is heard. The user chooses the file at the end.
public final class RecordingViewModel {

    /// The extension of the files, with its dot.
    static final String EXTENSION = ".wav";

    private final Engine engine;
    private final Dialogs dialogs;
    private final SoundViewModel sounds;
    private final ReadOnlyBooleanWrapper active = new ReadOnlyBooleanWrapper(this, "active");
    private Optional<Recording> recording = Optional.empty();

    /// Creates the state without a recording.
    ///
    /// @param engine  plays what is recorded
    /// @param dialogs asks the user
    /// @param sounds  knows the name of the piece
    RecordingViewModel(final Engine engine, final Dialogs dialogs, final SoundViewModel sounds) {
        this.engine = engine;
        this.dialogs = dialogs;
        this.sounds = sounds;
    }

    /// Returns whether a recording is running.
    ///
    /// @return the property
    public ReadOnlyBooleanProperty activeProperty() {
        return this.active.getReadOnlyProperty();
    }

    /// {@return how long the running recording is, in seconds, or 0}
    public double seconds() {
        return this.recording.map(Recording::seconds).orElse(0.0);
    }

    /// Starts a recording.
    public void start() {
        if (this.recording.isEmpty()) {
            try {
                this.recording = Optional.of(Recording.start(this.engine));
                this.active.set(true);
            } catch (final IOException e) {
                this.dialogs.showError(Messages.format("recording.error", e.toString()));
            }
        }
    }

    /// Ends the recording, if there is one, and lets the user save it.
    public void stop() {
        if (this.recording.isPresent()) {
            final var ended = this.recording.get();
            this.recording = Optional.empty();
            this.active.set(false);
            try {
                save(ended.stop());
            } catch (final IOException e) {
                this.dialogs.showError(Messages.format("recording.error", e.toString()));
            }
        }
    }

    /// Asks until the recording is saved or the user does not want it.
    private void save(final Path temporary) throws IOException {
        while (true) {
            final var suggested = FileNames.suggest(this.sounds.plainName(), EXTENSION);
            final var chosen = this.dialogs.chooseRecordingToSave(suggested)
                    .map(path -> FileNames.extend(path, EXTENSION));
            if (chosen.isPresent()) {
                try {
                    Files.move(temporary, chosen.get(), StandardCopyOption.REPLACE_EXISTING);
                    return;
                } catch (final IOException e) {
                    this.dialogs.showError(Messages.format("file.writeError", chosen.get().getFileName(),
                            e.toString()));
                }
            } else if (this.dialogs.confirmDiscard()) {
                Files.deleteIfExists(temporary);
                return;
            }
        }
    }
}
