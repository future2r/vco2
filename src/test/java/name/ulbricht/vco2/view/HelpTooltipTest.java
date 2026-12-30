package name.ulbricht.vco2.view;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HelpTooltipTest {

    @Test
    void everyTextBelongsToAControlOrJack() throws Exception {
        Fx.run(() -> {
            final var expected = new HashSet<>(Set.of("help.source", "help.start", "help.clear", "help.run",
                    "help.record", "help.device", "help.rename", "help.rhythms", "help.hold",
                    "help.control.STEP", "help.control.GATE"));
            Arrays.stream(Control.values()).peek(HelpTooltip::of).map(Enum::name)
                    .filter(name -> !name.matches("(STEP|GATE)_\\d+")).forEach(name ->
                            expected.add("help.control." + name));
            Arrays.stream(Jack.values()).filter(jack -> jack != Jack.TEN_VOLTS).peek(HelpTooltip::of)
                    .forEach(jack -> expected.add("help.jack." + jack));
            final var keys = Collections.list(Messages.getBundle().getKeys()).stream()
                    .filter(key -> key.startsWith("help.")).toList();
            assertEquals(expected, Set.copyOf(keys));
        });
    }

    @Test
    void aJackTellsWhatItIsWiredTo() throws Exception {
        final var before = Locale.getDefault();
        Locale.setDefault(Locale.ENGLISH);
        try {
            Fx.run(() -> {
                assertTrue(HelpTooltip.of(Jack.VCF_IN_4).getText().endsWith("connected to: VCO 3 sawtooth"));
                assertFalse(HelpTooltip.of(Jack.LEFT_IN).getText().contains("connected to"));
                assertTrue(HelpTooltip.of(Control.STEP_7).getText().startsWith("Step 7\n"));
            });
        } finally {
            Locale.setDefault(before);
        }
    }

    @Test
    void everythingThatIsOperatedIsExplained() throws Exception {
        Fx.run(() -> {
            final var panes = List.of(new PanelView(), new KeyboardPane(), new SequencerPane(), new EffectsPane(),
                    new DevicePane(), new RhythmPane());
            panes.forEach(HelpTooltipTest::assertExplained);
        });
    }

    private static void assertExplained(final Parent parent) {
        for (final var child : parent.getChildrenUnmodifiable()) {
            if (child instanceof PanelControl || child instanceof ButtonBase) {
                final var help = assertInstanceOf(HelpTooltip.class,
                        ((javafx.scene.control.Control) child).getTooltip(), child.toString());
                assertFalse(help.getText().isBlank());
            } else if (child instanceof final HBox row) {
                assertExplained(row);
            }
        }
    }

    @Test
    void longTextsAreWrapped() throws Exception {
        Fx.call(() -> {
            final var stage = new Stage();
            final var scene = new Scene(new Pane(), 400, 300);
            scene.getStylesheets().add(MainView.getStylesheet());
            stage.setScene(scene);
            stage.show();
            try {
                final var help = HelpTooltip.of(Jack.VCO2_KEYBOARD_IN);
                help.show(stage);
                final var root = help.getScene().getRoot();
                root.applyCss();
                assertTrue(help.getWidth() < 420, "width " + help.getWidth());
                assertTrue(help.getHeight() > 60, "height " + help.getHeight());
                final var folder = System.getProperty("pictures");
                if (folder != null) {
                    Fx.write(help.getScene().snapshot(null), Path.of(folder, "tooltip.png"));
                }
                return null;
            } finally {
                stage.close();
            }
        });
    }
}
