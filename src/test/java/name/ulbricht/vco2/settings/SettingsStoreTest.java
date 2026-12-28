package name.ulbricht.vco2.settings;

import java.util.Optional;
import java.util.prefs.Preferences;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsStoreTest {

    @BeforeEach
    void clearPreferences() {
        InMemoryPreferencesFactory.reset();
    }

    @Test
    void firstStartUsesTheDefaults() {
        assertEquals(Settings.DEFAULTS, new SettingsStore().load());
    }

    @Test
    void loadsWhatWasSaved() {
        final var settings = new Settings(Optional.of(new WindowState(-100, 20, 900, 600, true)));
        new SettingsStore().save(settings);

        assertEquals(settings, new SettingsStore().load());
    }

    @Test
    void damagedValuesAreReplacedByDefaults() {
        Preferences.userRoot().node("name/ulbricht/vco2/window").put("width", "900");

        assertEquals(Settings.DEFAULTS, new SettingsStore().load());
    }

    @Test
    void aWindowWithoutSizeIsIgnored() {
        final var window = Preferences.userRoot().node("name/ulbricht/vco2/window");
        window.putDouble("x", 10);
        window.putDouble("y", 10);
        window.putDouble("width", 0);
        window.putDouble("height", 600);

        assertEquals(Optional.empty(), new SettingsStore().load().window());
    }
}
