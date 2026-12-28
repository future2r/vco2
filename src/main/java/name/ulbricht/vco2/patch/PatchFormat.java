package name.ulbricht.vco2.patch;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Properties;

import name.ulbricht.vco2.patch.PatchFormatException.Problem;

/// Reads and writes patches as property files: `control.<name>=<position>` for every control and
/// `cable.<input>=<output>` for every cable.
public final class PatchFormat {

    private static final String FORMAT = "vco2.format";
    private static final String VERSION = "1";
    private static final String CONTROL = "control.";
    private static final String CABLE = "cable.";

    /// No patch is that large; protects against files that are something else.
    private static final int MAX_SIZE = 100_000;

    private PatchFormat() {
    }

    /// Writes a patch.
    ///
    /// @param patch  the patch
    /// @param output gets the text; it stays open
    /// @throws IOException if writing fails
    public static void write(final Patch patch, final OutputStream output) throws IOException {
        final var text = new StringBuilder();
        append(text, FORMAT, VERSION);
        patch.positions().forEach((control, position) -> append(text, CONTROL + control, position));
        patch.cables().forEach((input, source) -> append(text, CABLE + input, source));
        output.write(text.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void append(final StringBuilder text, final String key, final Object value) {
        text.append(key).append('=').append(value).append('\n');
    }

    /// Reads a patch. A control that is not mentioned gets its initial position.
    ///
    /// @param input the text; it stays open
    /// @return the patch
    /// @throws IOException          if reading fails
    /// @throws PatchFormatException if it is not a patch
    public static Patch read(final InputStream input) throws IOException, PatchFormatException {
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

        final var positions = new EnumMap<Control, Double>(Control.class);
        final var cables = new EnumMap<Jack, Jack>(Jack.class);
        for (final var key : properties.stringPropertyNames()) {
            final var value = properties.getProperty(key).strip();
            if (key.startsWith(CONTROL)) {
                positions.put(find(Control.class, key, CONTROL), position(key, value));
            } else if (key.startsWith(CABLE)) {
                final var jack = find(Jack.class, key, CABLE);
                cables.put(jack, output(key, jack, value));
            } else {
                throw new PatchFormatException(Problem.UNKNOWN_ENTRY, key);
            }
        }
        return new Patch(positions, cables);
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
