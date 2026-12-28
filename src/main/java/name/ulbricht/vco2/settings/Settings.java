package name.ulbricht.vco2.settings;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/// The values the application remembers between two starts.
///
/// @param window position and size of the main window, or empty before the first start
/// @param recent the files opened or saved last, the most recent first
public record Settings(Optional<WindowState> window, List<Path> recent) {

    /// How many recent files are remembered.
    public static final int MAX_RECENT_FILES = 8;

    /// The values of the first start.
    public static final Settings DEFAULTS = new Settings(Optional.empty(), List.of());

    /// Copies the list of recent files and limits it to [#MAX_RECENT_FILES].
    public Settings {
        recent = List.copyOf(recent.subList(0, Math.min(recent.size(), MAX_RECENT_FILES)));
    }
}
