package name.ulbricht.vco2.settings;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/// Keeps the [Settings] in the preferences of the user. Missing and damaged values are replaced by defaults.
public final class SettingsStore {

    private static final String NODE = "name/ulbricht/vco2";

    private static final String WINDOW = "window";

    private static final String RECENT = "recent";

    private static final System.Logger LOGGER = System.getLogger(SettingsStore.class.getName());

    private final Preferences preferences = Preferences.userRoot().node(NODE);

    /// Creates a store for the current user.
    public SettingsStore() {
        // the node is created by its field
    }

    /// Loads the settings.
    ///
    /// @return the stored values, with defaults for what is missing
    public Settings load() {
        return new Settings(loadWindow(), loadRecentFiles());
    }

    /// Stores the settings.
    ///
    /// @param settings the values to store
    public void save(final Settings settings) {
        settings.window().ifPresent(this::saveWindow);
        saveRecentFiles(settings.recent());
        try {
            this.preferences.flush();
        } catch (final BackingStoreException e) {
            LOGGER.log(System.Logger.Level.WARNING, "The settings cannot be stored", e);
        }
    }

    private Optional<WindowState> loadWindow() {
        final var node = this.preferences.node(WINDOW);
        final var window = new WindowState(node.getDouble("x", Double.NaN), node.getDouble("y", Double.NaN),
                node.getDouble("width", Double.NaN), node.getDouble("height", Double.NaN),
                node.getBoolean("maximized", false));
        // a sum is finite only if every value is
        return Double.isFinite(window.x() + window.y() + window.width() + window.height())
                && window.width() > 0 && window.height() > 0 ? Optional.of(window) : Optional.empty();
    }

    private void saveWindow(final WindowState window) {
        final var node = this.preferences.node(WINDOW);
        node.putDouble("x", window.x());
        node.putDouble("y", window.y());
        node.putDouble("width", window.width());
        node.putDouble("height", window.height());
        node.putBoolean("maximized", window.maximized());
    }

    private List<Path> loadRecentFiles() {
        final var node = this.preferences.node(RECENT);
        final var files = new ArrayList<Path>();
        for (var i = 0; i < Settings.MAX_RECENT_FILES; i++) {
            final var value = node.get(String.valueOf(i), "");
            if (value.isEmpty()) {
                break;
            }
            try {
                files.add(Path.of(value));
            } catch (InvalidPathException _) {
                // damaged: forget it
            }
        }
        return files;
    }

    private void saveRecentFiles(final List<Path> files) {
        final var node = this.preferences.node(RECENT);
        for (var i = 0; i < Settings.MAX_RECENT_FILES; i++) {
            if (i < files.size()) {
                node.put(String.valueOf(i), files.get(i).toString());
            } else {
                node.remove(String.valueOf(i));
            }
        }
    }
}
