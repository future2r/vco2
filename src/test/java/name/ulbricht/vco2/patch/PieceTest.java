package name.ulbricht.vco2.patch;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PieceTest {

    private static final Piece PIECE = Piece.of(Patch.INITIAL);

    @Test
    void missingDevicesAreOff() {
        assertEquals(Piece.DEVICES, PIECE.devices().size());
        assertTrue(PIECE.device(0).isOn());
        assertFalse(PIECE.device(3).isOn());
        final var devices = Collections.nCopies(Piece.DEVICES + 1, new Device("", Patch.INITIAL));
        assertThrows(IllegalArgumentException.class, () -> new Piece(devices, Map.of()));
    }

    @Test
    void aControlBelongsToADeviceOrToAll() {
        final var changed = PIECE.with(2, Control.VCF_RING, 0.4).with(2, Control.TEMPO, 0.9);
        assertEquals(0.4, changed.get(2, Control.VCF_RING));
        assertEquals(0, changed.get(0, Control.VCF_RING));
        assertEquals(0.9, changed.get(0, Control.TEMPO));
        assertThrows(IllegalArgumentException.class, () -> new Piece(List.of(), Map.of(Control.VCF_RING, 1.0)));
    }

    @Test
    void namesFitInOneLine() {
        assertEquals("a b", new Device(" a\nb ", Patch.INITIAL).name());
        // a note outside of the basic plane counts once and stays whole
        assertEquals("𝄞".repeat(Device.MAX_NAME), new Device("𝄞".repeat(Device.MAX_NAME + 1), Patch.INITIAL).name());
    }

    @Test
    void impossibleChordsAreRefused() {
        final var tooMany = IntStream.rangeClosed(0, Device.MAX_HELD).boxed().collect(Collectors.toSet());
        for (final var chord : List.of(tooMany, Set.of(-1), Set.of(128))) {
            assertThrows(IllegalArgumentException.class, () -> new Device("", Patch.INITIAL, chord));
        }
    }
}
