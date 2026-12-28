package name.ulbricht.vco2.settings;

import java.util.Optional;

/// The values the application remembers between two starts.
///
/// @param window position and size of the main window, or empty before the first start
public record Settings(Optional<WindowState> window) {

    /// The values of the first start.
    public static final Settings DEFAULTS = new Settings(Optional.empty());
}
