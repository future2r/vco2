package name.ulbricht.vco2.engine;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

import org.junit.jupiter.api.Test;

import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Plays into an output that only records, so that no audio device is needed and nothing is heard.
class AudioOutputTest {

    @Test
    void samplesBecomeLittleEndianNumbers() {
        final var bytes = new byte[8];
        AudioOutput.encode(new float[] {1, -1}, new float[] {0, 0.5f}, 1, 1, bytes);
        final var numbers = new short[4];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(numbers);
        assertArrayEquals(new short[] {32767, 0, -32767, 16384}, numbers);
    }

    @Test
    void closingFadesOutAndReleasesTheLine() throws Exception {
        final var engine = new Engine();
        engine.load(Piece.of(Patch.INITIAL.with(Control.VCA_GAIN, 1).with(Control.VCF_VCO3, 1)));
        final var recorded = new ByteArrayOutputStream();
        final var calls = new CopyOnWriteArrayList<String>();
        final var output = new AudioOutput(engine, () -> line(recorded, calls, false), List::of);
        waitFor(recorded, 200_000);
        output.close();

        assertEquals(List.of("start", "drain", "stop", "close"), calls);
        final var samples = ByteBuffer.wrap(recorded.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
        final var end = samples.limit();
        assertTrue(peak(samples.slice(end - 40_000, 20_000)) > 3000);
        assertTrue(peak(samples.slice(end - 10, 10)) < 100);
    }

    @Test
    void aBrokenDeviceDoesNotPreventClosing() throws Exception {
        final var calls = new CopyOnWriteArrayList<String>();
        new AudioOutput(new Engine(), () -> line(new ByteArrayOutputStream(), calls, true), List::of).close();
        assertEquals("close", calls.getLast());
    }

    /// There may be no other device at first.
    @Test
    void theSoundLeavesADeviceThatIsGone() throws Exception {
        final var calls = new CopyOnWriteArrayList<String>();
        final var recorded = new ByteArrayOutputStream();
        final var opened = new AtomicInteger();
        try (var _ = new AudioOutput(new Engine(), () -> switch (opened.incrementAndGet()) {
            case 1 -> line(new ByteArrayOutputStream(), calls, true);
            case 2 -> throw new IllegalArgumentException("no device");
            case 3 -> throw new LineUnavailableException();
            default -> line(recorded, new CopyOnWriteArrayList<>(), false);
        }, List::of)) {
            waitFor(recorded, 10_000);
            assertEquals(List.of("start", "stop", "close"), calls.subList(0, 3));
            assertEquals(4, opened.get());
        }
    }

    @Test
    void theSoundMovesToANewDevice() throws Exception {
        final var calls = new CopyOnWriteArrayList<String>();
        final var first = new ByteArrayOutputStream();
        final var second = new ByteArrayOutputStream();
        final var devices = new AtomicReference<>(List.of("loudspeaker"));
        final var opened = new AtomicInteger();
        try (var _ = new AudioOutput(new Engine(), () -> opened.incrementAndGet() == 1 ? line(first, calls, false)
                : line(second, new CopyOnWriteArrayList<>(), false), devices::get)) {
            waitFor(first, 10_000);
            // longer than between two looks at the devices
            Thread.sleep(700);
            assertEquals(1, opened.get());
            devices.set(List.of("loudspeaker", "headphones"));
            waitFor(second, 10_000);
            assertEquals(List.of("start", "stop", "close"), calls);
            assertEquals(2, opened.get());
        }
    }

    private static void waitFor(final ByteArrayOutputStream recorded, final int size) throws InterruptedException {
        final var end = System.nanoTime() + 20_000_000_000L;
        while (recorded.size() < size) {
            assertTrue(System.nanoTime() < end, "nothing is played");
            Thread.sleep(2);
        }
    }

    private static int peak(final ShortBuffer samples) {
        var peak = 0;
        while (samples.hasRemaining()) {
            peak = Math.max(peak, Math.abs(samples.get()));
        }
        return peak;
    }

    /// Creates a line that records what is written to it, or takes nothing if it is broken.
    private static SourceDataLine line(final ByteArrayOutputStream recorded, final List<String> calls,
            final boolean broken) {
        return (SourceDataLine) Proxy.newProxyInstance(AudioOutputTest.class.getClassLoader(),
                new Class<?>[] {SourceDataLine.class}, (_, method, arguments) -> {
                    if (!method.getName().equals("write")) {
                        calls.add(method.getName());
                        return null;
                    }
                    if (broken) {
                        return 0;
                    }
                    recorded.write((byte[]) arguments[0], (int) arguments[1], (int) arguments[2]);
                    return arguments[2];
                });
    }
}
