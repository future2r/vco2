package name.ulbricht.vco2.engine;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.patch.Control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CircuitTest {

    @Test
    void controlsMoveSmoothlyAndArrive() {
        final var circuit = new Circuit(96_000, 0);
        final var positions = new Positions();
        positions.set(Control.VCA_VCF, 1);
        circuit.move(positions);
        circuit.next(0, false, false, false);
        assertTrue(circuit.position(Control.VCA_VCF) < 0.01);
        run(circuit);
        assertEquals(1, circuit.position(Control.VCA_VCF));
        positions.set(Control.VCA_VCF, 0);
        circuit.move(positions);
        run(circuit);
        assertEquals(0, circuit.position(Control.VCA_VCF));
    }

    private static void run(final Circuit circuit) {
        for (var sample = 0; sample < 10_000; sample++) {
            circuit.next(0, false, false, false);
        }
    }
}
