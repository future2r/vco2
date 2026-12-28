package name.ulbricht.vco2.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Dialog;

import name.ulbricht.vco2.Messages;

/// Connects the main view with the application.
public final class MainViewController {

    @FXML
    private Parent rootPane;

    /// Creates the controller; the FXML loader calls this.
    public MainViewController() {
        // the FXML loader fills the fields later
    }

    @FXML
    private void handleExit() {
        Platform.exit();
    }

    @FXML
    private void handleAbout() {
        final var dialog = new Dialog<Void>();
        dialog.initOwner(this.rootPane.getScene().getWindow());
        dialog.setTitle(Messages.format("about.title"));
        dialog.setDialogPane(new AboutPane(AboutInfo.ofRuntime()));
        dialog.showAndWait();
    }
}
