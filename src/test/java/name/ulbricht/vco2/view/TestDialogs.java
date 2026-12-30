package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The [Dialogs] answered in code.
final class TestDialogs implements Dialogs {

    private Optional<Path> file = Optional.empty();
    private Optional<Path> recording = Optional.empty();
    private Answer answer = Answer.CANCEL;
    private int questions;
    private final List<String> errors = new ArrayList<>();

    /// Sets the file that is chosen from now on.
    void choose(final Path newFile) {
        this.file = Optional.of(newFile);
    }

    /// Sets the file for recordings; without one, they are dropped.
    void chooseForRecording(final Path newFile) {
        this.recording = Optional.of(newFile);
    }

    /// Sets the answer from now on; at first, it is [Answer#CANCEL].
    void answer(final Answer newAnswer) {
        this.answer = newAnswer;
    }

    /// Returns how often the user was asked whether to save or to drop something.
    int questions() {
        return this.questions;
    }

    /// Returns the errors that were shown.
    List<String> errors() {
        return this.errors;
    }

    @Override
    public Optional<Path> chooseFileToOpen() {
        return this.file;
    }

    @Override
    public Optional<Path> chooseFileToSave(final String suggestedName) {
        return this.file;
    }

    @Override
    public Optional<Path> chooseRecordingToSave(final String suggestedName) {
        return this.recording;
    }

    @Override
    public boolean confirmDiscard() {
        this.questions++;
        return true;
    }

    @Override
    public Optional<String> askForName(final String name) {
        return Optional.of(name + "!");
    }

    @Override
    public Answer askToSave(final String name) {
        this.questions++;
        return this.answer;
    }

    @Override
    public void showError(final String message) {
        this.errors.add(message);
    }
}
