package name.ulbricht.vco2.view;

import java.nio.file.Path;

import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.transform.Transform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.vco2.Messages;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SplashPaneTest {

    @Test
    void everythingIsInsideThePanel() throws Exception {
        Fx.run(() -> {
            final var pane = open();
            final var panel = pane.getLayoutBounds();
            for (final var child : pane.getChildren()) {
                assertTrue(panel.contains(child.getBoundsInParent()), child.toString());
            }
            assertTrue(pane.lookupAll(".print").stream().map(Print.class::cast)
                    .anyMatch(print -> print.getText().equals(Messages.format("splash.starting"))));
        });
    }

    /// Renders a picture at twice the size: `mvnw test -Dtest=SplashPaneTest -Dsplash=target/splash.png`.
    @Test
    @EnabledIfSystemProperty(named = "splash", matches = ".+")
    void renderPicture() throws Exception {
        Fx.write(Fx.call(() -> {
            final var parameters = new SnapshotParameters();
            parameters.setTransform(Transform.scale(2, 2));
            return open().snapshot(parameters, null);
        }), Path.of(System.getProperty("splash")));
    }

    private static SplashPane open() {
        final var pane = new SplashPane();
        new Scene(pane);
        pane.applyCss();
        pane.autosize();
        pane.layout();
        return pane;
    }
}
