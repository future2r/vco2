package name.ulbricht.vco2.view;

import java.util.function.Consumer;
import java.util.stream.Stream;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import name.ulbricht.vco2.library.Sound;

/// The library: a list of sounds in groups with what is known about them.
public final class LibraryPane extends StackPane {

    @FXML
    private VBox soundBox;

    private Consumer<Sound> onChoose = _ -> {
    };

    /// Creates the list of all sounds.
    public LibraryPane() {
        Fxml.loadInto(this);
        for (final var group : Sound.Group.values()) {
            this.soundBox.getChildren().add(label(group.title(), "sound-group"));
            Stream.of(Sound.values()).filter(sound -> sound.group() == group).map(this::entry)
                    .forEach(this.soundBox.getChildren()::add);
        }
    }

    private Button entry(final Sound sound) {
        final var content = new VBox(label(sound.title(), "sound-title"),
                label(sound.description(), "sound-description"), label(sound.source(), "sound-source"));
        final var button = new Button();
        button.getStyleClass().add("sound");
        button.setGraphic(content);
        button.setAccessibleText(sound.title());
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(_ -> this.onChoose.accept(sound));
        return button;
    }

    private static Label label(final String text, final String styleClass) {
        final var label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    /// Sets what happens when a sound is chosen.
    ///
    /// @param action gets the sound
    void setOnChoose(final Consumer<Sound> action) {
        this.onChoose = action;
    }
}
