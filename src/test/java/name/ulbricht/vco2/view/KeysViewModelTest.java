package name.ulbricht.vco2.view;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Holds chords and listens to them.
class KeysViewModelTest {

    /// Falls silent at once when no key is held.
    private static final Patch ORGAN = Patch.INITIAL.with(Control.VCF_VCO3, 1).with(Control.ADSR_ATTACK, 0)
            .with(Control.ADSR_SUSTAIN, 1).with(Control.ADSR_RELEASE, 0).with(Control.REVERB_LEFT, 0);

    private final Engine engine = new Engine();
    private final MainViewModel main = new MainViewModel(this.engine, new TestDialogs());
    private final KeysViewModel keys = this.main.keys();

    KeysViewModelTest() {
        this.main.setPiece(Piece.of(ORGAN).with(1, new Device("Second", ORGAN)));
    }

    @Test
    void aHeldChordSoundsOn() {
        this.keys.press(60);
        assertTrue(isHeard());
        this.keys.release(60);
        assertFalse(isHeard());

        this.keys.holdingProperty(0).set(true);
        this.keys.press(60);
        this.keys.press(64);
        this.keys.release(60);
        this.keys.release(64);
        assertTrue(isHeard());
        assertEquals(Set.of(60, 64), chord(0));

        // the next chord replaces it
        this.keys.press(65);
        assertEquals(Set.of(65), chord(0));
        this.keys.release(65);
        assertTrue(isHeard());
        this.keys.holdingProperty(0).set(false);
        assertFalse(isHeard());
        assertEquals(Set.of(), chord(0));
    }

    @Test
    void whatIsPlayedCanBeHeldAfterwards() {
        this.keys.press(60);
        this.keys.holdingProperty(0).set(true);
        this.keys.release(60);
        assertTrue(isHeard());
        // a pressed key is not cut off when the chord ends
        this.keys.press(60);
        this.keys.holdingProperty(0).set(false);
        assertTrue(isHeard());
        this.keys.release(60);
        assertFalse(isHeard());
    }

    @Test
    void anotherDeviceCanBePlayedMeanwhile() {
        this.keys.holdingProperty(0).set(true);
        this.keys.press(60);
        this.main.chooseDevice(1);
        assertTrue(isHeard());
        this.keys.press(72);
        this.keys.release(72);
        assertEquals(Set.of(60), chord(0));
        assertEquals(Set.of(), chord(1));
        this.main.positionProperty(0, Control.DEVICE_ON).set(0);
        assertFalse(isHeard());
        this.keys.press(72);
        assertTrue(isHeard());
        // its keys do not hang when the device is changed
        this.main.chooseDevice(0);
        assertFalse(isHeard());
    }

    @Test
    void theChordOfAPieceSoundsWhileItRuns() {
        this.main.setPiece(new Piece(this.main.getPiece().devices(), Map.of())
                .with(1, new Device("Pad", ORGAN, Set.of(48, 55))));
        assertTrue(this.keys.holdingProperty(1).get());
        assertFalse(isHeard());
        this.main.runningProperty().set(true);
        assertTrue(isHeard());
        assertEquals(0, this.main.positionProperty(Control.DEVICE_SEQUENCED).get());
        this.main.runningProperty().set(false);
        assertFalse(isHeard());

        this.main.runningProperty().set(true);
        this.main.setPiece(Piece.of(ORGAN));
        assertFalse(this.keys.holdingProperty(1).get());
        assertFalse(isHeard());
    }

    @Test
    void aChordHasALimit() {
        this.keys.holdingProperty(0).set(true);
        for (var key = 40; key < 80; key++) {
            this.keys.press(key);
        }
        assertEquals(Device.MAX_HELD, chord(0).size());
        for (var key = 40; key < 80; key++) {
            this.keys.release(key);
        }
        this.keys.holdingProperty(0).set(false);
        assertFalse(isHeard());
    }

    private Set<Integer> chord(final int device) {
        return this.main.getPiece().device(device).held();
    }

    private boolean isHeard() {
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        var peak = 0f;
        for (var block = 0; block < 300; block++) {
            this.engine.render(left, right);
            for (final var sample : left) {
                peak = block > 200 ? Math.max(peak, Math.abs(sample)) : 0;
            }
        }
        return peak > 0.01;
    }
}
