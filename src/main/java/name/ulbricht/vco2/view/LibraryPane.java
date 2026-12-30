package name.ulbricht.vco2.view;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Device;

/// The library: the sounds of all groups or of one, with what is known about the one the user points at.
public final class LibraryPane extends StackPane {

    private static final PseudoClass CURRENT = PseudoClass.getPseudoClass("current");

    @FXML
    private FlowPane filterBar;
    @FXML
    private ScrollPane scrollPane;
    @FXML
    private VBox soundBox;
    @FXML
    private Label sourceLabel;

    private final ToggleGroup filters = new ToggleGroup();
    private final List<Button> entries;

    private Consumer<Sound> onChoose = _ -> {
    };

    /// Creates the list of all sounds.
    public LibraryPane() {
        Fxml.loadInto(this);
        this.entries = Stream.of(Sound.values()).map(this::entry).toList();
        final var all = filter(Messages.format("library.all"), Optional.empty());
        Stream.of(Sound.Group.values()).forEach(group -> filter(group.title(), Optional.of(group)));
        all.fire();
        visibleProperty().subscribe(this::showHint);
    }

    /// Adds a button that shows one group, or all of them with their names.
    private ToggleButton filter(final String text, final Optional<Sound.Group> group) {
        final var button = new ToggleButton(text);
        button.setToggleGroup(this.filters);
        button.setOnAction(_ -> {
            // a second click would leave no filter at all
            button.setSelected(true);
            show(group);
        });
        this.filterBar.getChildren().add(button);
        return button;
    }

    private void show(final Optional<Sound.Group> filter) {
        final var children = this.soundBox.getChildren();
        children.clear();
        for (final var group : filter.map(List::of).orElseGet(() -> List.of(Sound.Group.values()))) {
            if (filter.isEmpty()) {
                children.add(label(group.title(), "sound-group"));
            }
            this.entries.stream().filter(entry -> soundOf(entry).group() == group).forEach(children::add);
        }
        this.scrollPane.setVvalue(0);
        showHint();
    }

    private void showHint() {
        this.sourceLabel.setText(Messages.format("library.hint"));
    }

    private Button entry(final Sound sound) {
        final var texts = new VBox(label(sound.title(), "sound-title"),
                label(sound.description(), "sound-description"));
        HBox.setHgrow(texts, Priority.ALWAYS);
        final var play = label(playOf(sound), "sound-play");
        play.setMinWidth(USE_PREF_SIZE);
        final var content = new HBox(texts, play);
        content.getStyleClass().add("sound-content");
        final var button = new Button();
        button.getStyleClass().add("sound");
        button.setUserData(sound);
        button.setGraphic(content);
        button.setAccessibleText(sound.title());
        button.setAccessibleHelp(String.join(". ", sound.description(), playOf(sound), sound.source()));
        button.setMaxWidth(Double.MAX_VALUE);
        content.prefWidthProperty().bind(button.widthProperty());
        button.setOnAction(_ -> this.onChoose.accept(sound));
        button.hoverProperty().subscribe(hovered -> showSource(sound, hovered));
        button.focusedProperty().subscribe(focused -> showSource(sound, focused));
        return button;
    }

    private void showSource(final Sound sound, final boolean pointed) {
        if (pointed) {
            this.sourceLabel.setText(sound.source());
        }
    }

    /// Returns what makes a sound be heard, or that it is a piece and how many devices it needs.
    private static String playOf(final Sound sound) {
        return sound.group() == Sound.Group.PIECES
                ? Messages.format("library.piece", sound.piece().devices().stream().filter(Device::isOn).count())
                : sound.play().title();
    }

    private static Sound soundOf(final Node entry) {
        return (Sound) entry.getUserData();
    }

    private static Label label(final String text, final String styleClass) {
        final var label = new Label(text);
        label.getStyleClass().add(styleClass);
        return label;
    }

    /// Marks the sound that is loaded.
    ///
    /// @param sound the sound; empty if the patch is not from the library
    void setCurrent(final Optional<Sound> sound) {
        this.entries.forEach(entry -> entry.pseudoClassStateChanged(CURRENT,
                sound.filter(soundOf(entry)::equals).isPresent()));
    }

    /// Sets what happens when a sound is chosen.
    ///
    /// @param action gets the sound
    void setOnChoose(final Consumer<Sound> action) {
        this.onChoose = action;
    }
}
