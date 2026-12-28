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

    /// Lets the user choose a sound to open.
    ///
    /// @return the file, or empty if the user cancelled
    Optional<Path> chooseFileToOpen();

    /// Lets the user choose where to save a sound.
    ///
    /// @param suggestedName the file name to suggest
    /// @return the file, or empty if the user cancelled
    Optional<Path> chooseFileToSave(String suggestedName);

    /// Asks whether to save the changes of a sound before another one replaces it.
    ///
    /// @param name the name of the sound
    /// @return the answer
    Answer askToSave(String name);

    /// Shows an error.
    ///
    /// @param message the text for the user
    void showError(String message);
}
