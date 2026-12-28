package name.ulbricht.vco2.view;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;

import name.ulbricht.vco2.Messages;

/// Connects the main view with the application.
public final class MainViewController {

    @FXML
    private Parent rootPane;
    @FXML
    private PanelView panelView;
    @FXML
    private ScopeView scopeView;
    @FXML
    private Label statusLabel;

    private final MainViewModel viewModel;

    /// Creates the controller.
    ///
    /// @param viewModel the state of the window
    MainViewController(final MainViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @FXML
    private void initialize() {
        this.panelView.connect(this.viewModel);
        this.scopeView.setBuffer(this.viewModel.scope());
        this.statusLabel.textProperty().bind(this.viewModel.statusProperty());
    }

    @FXML
    private void handleUnplugAll() {
        this.viewModel.unplugAll();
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
