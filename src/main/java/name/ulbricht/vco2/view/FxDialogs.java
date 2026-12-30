package name.ulbricht.vco2.view;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Supplier;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.Region;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import name.ulbricht.vco2.Messages;

/// The [Dialogs] as JavaFX windows in front of the main window.
final class FxDialogs implements Dialogs {

    private final Supplier<Window> owner;
    private Optional<File> folder = Optional.empty();

    /// Creates the dialogs.
    ///
    /// @param owner the main window, once it exists
    FxDialogs(final Supplier<Window> owner) {
        this.owner = owner;
    }

    @Override
    public Optional<Path> chooseFileToOpen() {
        return remember(chooser("dialog.open.title", "dialog.filter", SoundViewModel.EXTENSION)
                .showOpenDialog(this.owner.get()));
    }

    @Override
    public Optional<Path> chooseFileToSave(final String suggestedName) {
        final var chooser = chooser("dialog.save.title", "dialog.filter", SoundViewModel.EXTENSION);
        chooser.setInitialFileName(suggestedName);
        return remember(chooser.showSaveDialog(this.owner.get()));
    }

    @Override
    public Optional<Path> chooseRecordingToSave(final String suggestedName) {
        final var chooser = chooser("dialog.recording.title", "dialog.recording.filter", RecordingViewModel.EXTENSION);
        chooser.setInitialFileName(suggestedName);
        return remember(chooser.showSaveDialog(this.owner.get()));
    }

    @Override
    public boolean confirmDiscard() {
        final var discard = new ButtonType(Messages.format("dialog.discard.discard"), ButtonBar.ButtonData.YES);
        final var back = new ButtonType(Messages.format("dialog.discard.back"), ButtonBar.ButtonData.CANCEL_CLOSE);
        final var alert = alert(Alert.AlertType.CONFIRMATION, Messages.format("dialog.discard.text"), discard, back);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(discard::equals).isPresent();
    }

    @Override
    public Optional<String> askForName(final String name) {
        final var dialog = new TextInputDialog(name);
        dialog.initOwner(this.owner.get());
        dialog.setTitle(Messages.format("dialog.name.title"));
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        dialog.setContentText(Messages.format("dialog.name.text"));
        return dialog.showAndWait();
    }

    private FileChooser chooser(final String title, final String filter, final String extension) {
        final var chooser = new FileChooser();
        chooser.setTitle(Messages.format(title));
        this.folder.filter(File::isDirectory).ifPresent(chooser::setInitialDirectory);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(Messages.format(filter), "*" + extension));
        return chooser;
    }

    private Optional<Path> remember(final File file) {
        final var chosen = Optional.ofNullable(file);
        chosen.map(File::getParentFile).ifPresent(parent -> this.folder = Optional.of(parent));
        return chosen.map(File::toPath);
    }

    @Override
    public Answer askToSave(final String name) {
        final var save = new ButtonType(Messages.format("dialog.unsaved.save"), ButtonBar.ButtonData.YES);
        final var discard = new ButtonType(Messages.format("dialog.unsaved.discard"), ButtonBar.ButtonData.NO);
        final var alert = alert(Alert.AlertType.CONFIRMATION, Messages.format("dialog.unsaved.text", name), save,
                discard, ButtonType.CANCEL);
        alert.setHeaderText(Messages.format("dialog.unsaved.header"));
        final var answer = alert.showAndWait();
        if (answer.isEmpty() || answer.get() == ButtonType.CANCEL) {
            return Answer.CANCEL;
        }
        return answer.get() == save ? Answer.SAVE : Answer.DISCARD;
    }

    @Override
    public void showError(final String message) {
        final var alert = alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    private Alert alert(final Alert.AlertType type, final String text, final ButtonType... buttons) {
        final var alert = new Alert(type, text, buttons);
        alert.initOwner(this.owner.get());
        alert.setTitle(Messages.format("application.title"));
        // on a scaled screen, the last line of the text would be cut off
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        return alert;
    }
}
