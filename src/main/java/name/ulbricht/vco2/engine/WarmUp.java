package name.ulbricht.vco2.engine;

import java.util.Collections;
import java.util.Map;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

/// Plays a piece that uses every module, without a sound. The virtual machine compiles the code that it runs often;
/// before that, a slow processor cannot keep up with several devices.
public final class WarmUp {

    /// A piece that keeps all modules of all devices busy.
    static final Piece EVERYTHING = new Piece(Collections.nCopies(Piece.DEVICES, new Device("",
            Patch.INITIAL.with(Control.STRINGS_ON, 1).with(Control.PHASER_ON, 1).with(Control.ECHO_ON, 1)
                    .with(Control.VCF_VCO1, 0.5).with(Control.VCF_VCO2, 0.5).with(Control.VCF_VCO3, 0.5)
                    .with(Control.VCF_NOISE, 0.5).with(Control.NOISE_LEVEL, 1).with(Control.DEVICE_SEQUENCED, 1))),
            Map.of(Control.RHYTHM_ON, 1.0, Control.RHYTHM_RHUMBA, 1.0));

    /// Two seconds of sound; less than half of it is enough.
    private static final int BLOCKS = 750;

    private WarmUp() {
    }

    /// Runs the code until it is compiled.
    public static void run() {
        final var engine = new Engine();
        engine.load(EVERYTHING);
        for (var device = 0; device < Piece.DEVICES; device++) {
            engine.press(device, 60);
        }
        engine.setRunning(true);
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        for (var block = 0; block < BLOCKS; block++) {
            engine.render(left, right);
        }
    }
}
