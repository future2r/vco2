package name.ulbricht.vco2.view;

import java.util.List;
import java.util.stream.Collectors;

import javafx.beans.binding.Bindings;
import javafx.beans.value.ObservableBooleanValue;
import javafx.fxml.FXML;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.layout.HBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Piece;

/// The rhythm in the bar above the panel. Several rhythms can be mixed.
public final class RhythmPane extends HBox {

    private static final List<Control> RHYTHMS = List.of(Control.RHYTHM_SWING, Control.RHYTHM_ROCK,
            Control.RHYTHM_SLOW_ROCK, Control.RHYTHM_RHUMBA, Control.RHYTHM_BOSSA_NOVA);

    @FXML
    private Label titleLabel;
    @FXML
    private MenuButton rhythmButton;

    /// Creates a rhythm that is not connected.
    public RhythmPane() {
        Fxml.loadInto(this);
    }

    /// Connects the rhythm. This is done once.
    ///
    /// @param viewModel the state of the window
    /// @param narrow    whether there is little room: then there is no title
    void connect(final MainViewModel viewModel, final ObservableBooleanValue narrow) {
        this.titleLabel.visibleProperty().bind(Bindings.not(narrow));
        this.titleLabel.managedProperty().bind(this.titleLabel.visibleProperty());
        PanelControls.connect(this, viewModel);
        viewModel.marksProperty().subscribe(marks -> Hint.show(this, marks));
        viewModel.lessons().stepProperty().subscribe(step -> Hint.mark(this.rhythmButton, step, Place.RHYTHMS));
        for (final var rhythm : RHYTHMS) {
            final var item = new CheckMenuItem(name(rhythm));
            final var position = viewModel.positionProperty(rhythm);
            position.subscribe(on -> item.setSelected(on.doubleValue() > 0.5));
            item.setOnAction(_ -> position.set(position.get() > 0.5 ? 0 : 1));
            this.rhythmButton.getItems().add(item);
        }
        viewModel.pieceProperty().subscribe(this::show);
    }

    private void show(final Piece piece) {
        final var names = RHYTHMS.stream().filter(rhythm -> piece.common().get(rhythm) > 0.5).map(RhythmPane::name)
                .collect(Collectors.joining(" + "));
        this.rhythmButton.setText(names.isEmpty() ? Messages.format("rhythm.none") : names);
    }

    private static String name(final Control rhythm) {
        return Messages.format("rhythm." + rhythm);
    }
}
