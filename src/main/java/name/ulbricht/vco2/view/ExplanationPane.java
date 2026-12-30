package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.library.Sound;

/// Explains how the loaded sound is made. It takes no room while it is closed.
public final class ExplanationPane extends VBox {

    @FXML
    private ScrollPane scrollPane;
    @FXML
    private VBox pointBox;

    private ExplanationViewModel viewModel;

    /// The sound whose points are listed.
    private Optional<Sound> listed = Optional.empty();

    /// Creates an explanation that is not connected.
    public ExplanationPane() {
        Fxml.loadInto(this);
    }

    /// Connects the explanation. This is done once.
    ///
    /// @param newViewModel the state of the explanation
    void connect(final ExplanationViewModel newViewModel) {
        this.viewModel = newViewModel;
        newViewModel.pointProperty().subscribe(this::show);
    }

    private void show(final Optional<Point> point) {
        setVisible(point.isPresent());
        setManaged(point.isPresent());
        point.ifPresent(this::showPoint);
    }

    private void showPoint(final Point point) {
        if (!this.listed.equals(Optional.of(point.sound()))) {
            this.listed = Optional.of(point.sound());
            this.pointBox.getChildren().setAll(point.sound().points().stream().map(this::entry).toList());
            this.scrollPane.setVvalue(0);
        }
        this.pointBox.getChildren().forEach(entry ->
                ((ToggleButton) entry.lookup(".toggle-button")).setSelected(point.equals(entry.getUserData())));
    }

    private VBox entry(final Point point) {
        final var button = new ToggleButton(Messages.format("explanation.point", point.index() + 1, point.title()));
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAccessibleHelp(point.explanation());
        button.setOnAction(_ -> {
            // a second click does not take the choice back
            button.setSelected(true);
            this.viewModel.choose(point);
        });
        final var entry = new VBox(button, new Label(point.explanation()));
        entry.getStyleClass().add("point");
        entry.setUserData(point);
        entry.addEventHandler(MouseEvent.MOUSE_CLICKED, _ -> this.viewModel.choose(point));
        return entry;
    }

    @FXML
    private void handleClose() {
        this.viewModel.close();
    }
}
