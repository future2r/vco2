package name.ulbricht.vco2.patch;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import name.ulbricht.vco2.patch.PatchFormatException.Problem;

/// Reads and writes sounds and pieces as property files. A sound has `control.<name>=<position>` for every control and
/// `cable.<input>=<output>` for every cable. In a piece, these entries begin with the device, for example
/// `device1.control.<name>`; `device1.name` and `device1.held` are its name and the held keys, and an entry without a
/// device belongs to a shared control.
public final class PatchFormat {

    private static final String FORMAT = "vco2.format";
    private static final String VERSION = "1";
    private static final String CONTROL = "control.";
    private static final String CABLE = "cable.";
    private static final String DEVICE = "device";
    private static final String NAME = "name";
    private static final String HELD = "held";

    /// No piece is that large; protects against files that are something else.
    private static final int MAX_SIZE = 100_000;

    private PatchFormat() {
    }

    /// Writes a sound or a piece. A sound does not contain its place in the mix.
    ///
    /// @param contents what to write
    /// @param output   gets the text; it stays open
    /// @throws IOException if writing fails
    public static void write(final Contents contents, final OutputStream output) throws IOException {
        final var text = new StringBuilder();
        append(text, FORMAT, VERSION);
        switch (contents) {
            case final Patch patch -> append(text, "", patch, control -> !control.isMixer());
            case final Piece piece -> {
                piece.common().forEach((control, position) -> append(text, CONTROL + control, position));
                for (var number = 0; number < Piece.DEVICES; number++) {
                    append(text, DEVICE + (number + 1) + ".", piece.device(number));
                }
            }
        }
        output.write(text.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void append(final StringBuilder text, final String prefix, final Device device) {
        append(text, prefix + NAME, device.name().replace("\\", "\\\\"));
        append(text, prefix + HELD, device.held().stream().map(String::valueOf).collect(Collectors.joining(" ")));
        append(text, prefix, device.patch(), _ -> true);
    }

    private static void append(final StringBuilder text, final String prefix, final Patch patch,
            final Predicate<Control> written) {
        patch.positions().forEach((control, position) -> {
            if (written.test(control)) {
                append(text, prefix + CONTROL + control, position);
            }
        });
        patch.cables().forEach((input, source) -> append(text, prefix + CABLE + input, source));
    }

    private static void append(final StringBuilder text, final String key, final Object value) {
        text.append(key).append('=').append(value).append('\n');
    }

    /// Reads a sound or a piece. A control that is not mentioned gets its initial position, a device that is not
    /// mentioned is switched off.
    ///
    /// @param input the text; it stays open
    /// @return a piece if the text mentions a device, otherwise a sound
    /// @throws IOException          if reading fails
    /// @throws PatchFormatException if it is neither
    public static Contents read(final InputStream input) throws IOException, PatchFormatException {
        final var bytes = input.readNBytes(MAX_SIZE + 1);
        final var properties = new Properties();
        try {
            properties.load(new InputStreamReader(new ByteArrayInputStream(bytes), StandardCharsets.UTF_8));
        } catch (IllegalArgumentException _) {
            // a malformed Unicode escape
            throw new PatchFormatException(Problem.UNKNOWN_FORMAT, "");
        }
        if (bytes.length > MAX_SIZE || !VERSION.equals(properties.remove(FORMAT))) {
            throw new PatchFormatException(Problem.UNKNOWN_FORMAT, "");
        }
        final var entries = new TreeMap<String, String>();
        properties.stringPropertyNames().forEach(key -> entries.put(key, properties.getProperty(key).strip()));
        final var last = lastDevice(entries.keySet());
        if (last == 0) {
            return readPatch(entries, "", control -> !control.isCommon() && !control.isMixer());
        }
        final var devices = new ArrayList<Device>();
        for (var number = 1; number <= last; number++) {
            final var prefix = DEVICE + number + ".";
            final var own = new TreeMap<String, String>();
            entries.forEach((key, value) -> {
                if (key.startsWith(prefix)) {
                    own.put(key, value);
                }
            });
            entries.keySet().removeAll(own.keySet());
            devices.add(own.isEmpty() ? Device.OFF : readDevice(own, prefix));
        }
        return new Piece(devices, readPositions(entries));
    }

    private static int lastDevice(final Set<String> keys) {
        for (var number = Piece.DEVICES; number > 0; number--) {
            final var prefix = DEVICE + number + ".";
            if (keys.stream().anyMatch(key -> key.startsWith(prefix))) {
                return number;
            }
        }
        return 0;
    }

    private static Device readDevice(final Map<String, String> entries, final String prefix)
            throws PatchFormatException {
        final var name = Objects.requireNonNullElse(entries.remove(prefix + NAME), "");
        final var held = Objects.requireNonNullElse(entries.remove(prefix + HELD), "");
        final var patch = readPatch(entries, prefix, control -> !control.isCommon());
        try {
            return new Device(name, patch, Pattern.compile(" +").splitAsStream(held).filter(key -> !key.isEmpty())
                    .map(Integer::valueOf).collect(Collectors.toSet()));
        } catch (IllegalArgumentException _) {
            throw new PatchFormatException(Problem.INVALID_VALUE, prefix + HELD);
        }
    }

    private static Map<Control, Double> readPositions(final Map<String, String> entries) throws PatchFormatException {
        final var positions = new EnumMap<Control, Double>(Control.class);
        for (final var entry : entries.entrySet()) {
            final var control = control(entry.getKey(), "", Control::isCommon);
            positions.put(control, position(entry.getKey(), entry.getValue()));
        }
        return positions;
    }

    private static Patch readPatch(final Map<String, String> entries, final String prefix,
            final Predicate<Control> allowed) throws PatchFormatException {
        final var positions = new EnumMap<Control, Double>(Control.class);
        final var cables = new EnumMap<Jack, Jack>(Jack.class);
        for (final var entry : entries.entrySet()) {
            final var key = entry.getKey();
            if (key.startsWith(prefix + CABLE)) {
                final var jack = find(Jack.class, key, prefix + CABLE);
                cables.put(jack, output(key, jack, entry.getValue()));
            } else {
                positions.put(control(key, prefix, allowed), position(key, entry.getValue()));
            }
        }
        return new Patch(positions, cables);
    }

    private static Control control(final String key, final String prefix, final Predicate<Control> allowed)
            throws PatchFormatException {
        if (key.startsWith(prefix + CONTROL)) {
            final var control = find(Control.class, key, prefix + CONTROL);
            if (allowed.test(control)) {
                return control;
            }
        }
        throw new PatchFormatException(Problem.UNKNOWN_ENTRY, key);
    }

    private static <E extends Enum<E>> E find(final Class<E> type, final String key, final String prefix)
            throws PatchFormatException {
        try {
            return Enum.valueOf(type, key.substring(prefix.length()));
        } catch (IllegalArgumentException _) {
            throw new PatchFormatException(Problem.UNKNOWN_ENTRY, key);
        }
    }

    private static double position(final String key, final String value) throws PatchFormatException {
        try {
            final var position = Double.parseDouble(value);
            if (position >= 0 && position <= 1) {
                return position;
            }
        } catch (NumberFormatException _) {
            // reported like a number out of range
        }
        throw new PatchFormatException(Problem.INVALID_VALUE, key);
    }

    private static Jack output(final String key, final Jack input, final String value) throws PatchFormatException {
        try {
            final var output = Jack.valueOf(value);
            if (Patch.canConnect(output, input)) {
                return output;
            }
        } catch (IllegalArgumentException _) {
            // reported like a cable between two inputs
        }
        throw new PatchFormatException(Problem.INVALID_VALUE, key);
    }
}
