package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.control.Tooltip;
import javafx.util.Duration;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

/// Explains in a few words what a control or a jack does.
public final class HelpTooltip extends Tooltip {

    private static final double MAX_WIDTH = 380;

    /// Long enough to read the text at leisure.
    private static final Duration READING_TIME = Duration.minutes(1);

    /// Creates a tooltip without a text; the FXML file sets it.
    public HelpTooltip() {
        setWrapText(true);
        setMaxWidth(MAX_WIDTH);
        setShowDuration(READING_TIME);
    }

    private HelpTooltip(final List<String> lines) {
        this();
        setText(String.join("\n", lines));
    }

    /// Explains a control.
    ///
    /// @param control the control
    /// @return the tooltip with the name of the control and what it does
    static HelpTooltip of(final Control control) {
        return new HelpTooltip(List.of(control.label(), text("help.control." + topic(control))));
    }

    /// Explains a jack.
    ///
    /// @param jack the jack
    /// @return the tooltip with the name of the jack, what it does and what it is wired to inside
    static HelpTooltip of(final Jack jack) {
        final var lines = new ArrayList<>(List.of(jack.label(), text("help.jack." + jack)));
        jack.source().ifPresent(source -> lines.add(Messages.format("help.source", source.label())));
        return new HelpTooltip(lines);
    }

    /// All steps of the sequencer share their texts.
    private static String topic(final Control control) {
        return switch (control.scale()) {
            case STEP -> "STEP";
            case SWITCH -> control.compareTo(Control.GATE_1) < 0 || control.isMixer() ? control.name() : "GATE";
            default -> control.name();
        };
    }

    private static String text(final String key) {
        return Messages.getBundle().getString(key);
    }
}
