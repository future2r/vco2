package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.Optional;

/// The dialogs the view models need. The view shows them as JavaFX windows; tests answer them in code.
public interface Dialogs {

    /// The answer to the question whether to save changes.
    enum Answer {

        /// Save the changes first.
        SAVE,

        /// Go on without saving.
        DISCARD,

        /// Do not go on.
        CANCEL
    }

    /// Lets the user choose a piece or a sound to open.
    ///
    /// @return the file, or empty if the user cancelled
    Optional<Path> chooseFileToOpen();

    /// Lets the user choose where to save a piece or a sound.
    ///
    /// @param suggestedName the file name to suggest
    /// @return the file, or empty if the user cancelled
    Optional<Path> chooseFileToSave(String suggestedName);

    /// Lets the user choose where to save a recording.
    ///
    /// @param suggestedName the file name to suggest
    /// @return the file, or empty if the user cancelled
    Optional<Path> chooseRecordingToSave(String suggestedName);

    /// Asks whether a recording that was not saved is to be dropped.
    ///
    /// @return whether to drop it
    boolean confirmDiscard();

    /// Asks for the name of a device.
    ///
    /// @param name the current name
    /// @return the new name, or empty if the user cancelled
    Optional<String> askForName(String name);

    /// Asks whether to save the changes of a piece before another one replaces it.
    ///
    /// @param name the name of the piece
    /// @return the answer
    Answer askToSave(String name);

    /// Shows an error.
    ///
    /// @param message the text for the user
    void showError(String message);
}
