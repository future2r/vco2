package name.ulbricht.vco2.engine;

import java.util.Collections;
import java.util.Map;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Checks what keeps the render thread from stalling.
class RenderThreadTest {

    private static final Piece EVERYTHING = new Piece(Collections.nCopies(Piece.DEVICES, new Device("",
            Patch.INITIAL.with(Control.STRINGS_ON, 1).with(Control.PHASER_ON, 1).with(Control.ECHO_ON, 1)
                    .with(Control.VCF_VCO1, 0.5).with(Control.VCF_VCO2, 0.5).with(Control.VCF_VCO3, 0.5)
                    .with(Control.VCF_NOISE, 0.5).with(Control.NOISE_LEVEL, 1).with(Control.DEVICE_SEQUENCED, 1))),
            Map.of(Control.RHYTHM_ON, 1.0, Control.RHYTHM_RHUMBA, 1.0));

    /// The garbage collector would stop the thread.
    @Test
    void renderingAllocatesNoMemory() throws Exception {
        final var player = new Player(EVERYTHING);
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        // the first calls load classes and are compiled
        play(player.engine(), left, right, 3000);

        final var before = allocatedBytes();
        play(player.engine(), left, right, 1000);
        final var allocated = allocatedBytes() - before;

        // reading the counter may allocate a little itself
        assertTrue(allocated < 5000, allocated + " bytes");
    }

    /// The limit is generous, because other programs may be running.
    @Test
    void renderingIsMuchFasterThanPlaying() {
        final var player = new Player(EVERYTHING);
        player.engine().press(0, 60);
        player.engine().setRunning(true);
        player.play(2);
        final var start = System.nanoTime();
        player.play(4);
        final var seconds = (System.nanoTime() - start) / 1e9;
        System.getLogger(RenderThreadTest.class.getName()).log(System.Logger.Level.INFO,
                "Rendering takes " + Math.round(seconds / 4 * 100) + " percent of the playing time");
        assertTrue(seconds < 3, seconds + " seconds for 4 seconds");
    }

    @Test
    void theQueueKeepsTheOrderAndDropsWhatDoesNotFit() {
        final var queue = new EventQueue();
        for (var event = 0; event < 300; event++) {
            queue.write(event);
        }
        for (var event = 0; event < 256; event++) {
            assertEquals(event, queue.read());
        }
        assertEquals(EventQueue.NONE, queue.read());
        queue.write(5);
        assertEquals(5, queue.read());
    }

    private static void play(final Engine engine, final float[] left, final float[] right, final int blocks) {
        for (var block = 0; block < blocks; block++) {
            if (block % 20 == 0) {
                engine.press(block / 20 % Piece.DEVICES, 60 + block % 7);
            } else if (block % 100 == 50) {
                engine.setRunning(block % 200 == 50);
            } else if (block % 100 == 70) {
                // resting and waking up belong to it
                engine.move(1, Control.DEVICE_ON, block % 200 == 70 ? 0 : 1);
            } else if (block % 20 == 10) {
                engine.releaseAll(block / 20 % Piece.DEVICES);
            }
            engine.render(left, right);
        }
    }

    /// Asks the virtual machine; by reflection, because the module of the tests does not read this one.
    private static long allocatedBytes() throws Exception {
        final var bean = Class.forName("java.lang.management.ManagementFactory").getMethod("getThreadMXBean")
                .invoke(null);
        return (long) Class.forName("com.sun.management.ThreadMXBean").getMethod("getCurrentThreadAllocatedBytes")
                .invoke(bean);
    }
}
