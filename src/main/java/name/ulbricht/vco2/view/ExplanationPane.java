package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.VBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Device;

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
            this.pointBox.getChildren().setAll(entries(point.sound()));
            this.scrollPane.setVvalue(0);
        }
        for (final var entry : this.pointBox.getChildren()) {
            if (entry.lookup(".toggle-button") instanceof final ToggleButton button) {
                button.setSelected(point.equals(entry.getUserData()));
            }
        }
    }

    /// Lists the points, in a piece below the names of the devices they are about.
    private List<Node> entries(final Sound sound) {
        final var entries = new ArrayList<Node>();
        final var devices = sound.piece().devices();
        final var several = devices.stream().filter(Device::isOn).count() > 1;
        var device = -1;
        for (final var point : sound.points()) {
            if (several && point.marks().device() != device) {
                device = point.marks().device();
                final var heading = new Label(Messages.format("status.device", device + 1, devices.get(device).name()));
                heading.getStyleClass().add("point-device");
                entries.add(heading);
            }
            entries.add(entry(point));
        }
        return entries;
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
