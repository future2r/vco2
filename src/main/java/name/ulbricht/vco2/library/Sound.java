package name.ulbricht.vco2.library;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.PatchFormat;
import name.ulbricht.vco2.patch.PatchFormatException;

/// The sounds of the library. Each one is a file beside this class; its texts are in the messages.
///
/// They are starting points to turn on from: the original settings are not known.
public enum Sound {

    /// The melody of "Oxygène 4".
    OXYGENE_LEAD,

    /// The waves of "Oxygène 6".
    OXYGENE_WAVES,

    /// The strings that lie under the whole of "Oxygène".
    OXYGENE_STRINGS,

    /// A sequence in the manner of "Equinoxe".
    EQUINOXE_SEQUENCE,

    /// Random signals from space.
    SPACE_SIGNALS,

    /// One oscillator, filter and envelope, to build a sound from.
    BASIC;

    /// {@return the name in the language of the user}
    public String title() {
        return text("title");
    }

    /// {@return how the sound is made, in the language of the user}
    public String description() {
        return text("description");
    }

    /// {@return what is known about the original, in the language of the user}
    public String source() {
        return text("source");
    }

    private String text(final String kind) {
        return Messages.format("sound." + this + "." + kind);
    }

    /// {@return the patch}
    public Patch load() {
        final var name = name().toLowerCase(Locale.ROOT).replace('_', '-') + ".vco2";
        try (var input = Sound.class.getResourceAsStream(name)) {
            return PatchFormat.read(input);
        } catch (final IOException e) {
            throw new UncheckedIOException(e);
        } catch (final PatchFormatException e) {
            // the file is part of the application
            throw new IllegalStateException(name, e);
        }
    }
}
