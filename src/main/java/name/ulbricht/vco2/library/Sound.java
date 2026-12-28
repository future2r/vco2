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
    OXYGENE_LEAD(Group.OXYGENE),

    /// The waves of "Oxygène 6".
    OXYGENE_WAVES(Group.OXYGENE),

    /// The strings that lie under the whole of "Oxygène".
    OXYGENE_STRINGS(Group.OXYGENE),

    /// A sequence in the manner of "Equinoxe".
    EQUINOXE_SEQUENCE(Group.EQUINOXE),

    /// The strings of "Equinoxe 1".
    EQUINOXE_STRINGS(Group.EQUINOXE),

    /// Rain and falling drops.
    EQUINOXE_RAIN(Group.EQUINOXE),

    /// A tone that climbs in steps.
    STAIRCASE(Group.PATCHED),

    /// A tone that alternates with its fifth.
    TRILL(Group.PATCHED),

    /// A tone as if played backwards.
    REVERSED(Group.PATCHED),

    /// A pad whose pulse gets wider and narrower.
    PULSATING(Group.PATCHED),

    /// A rotor.
    HELICOPTER(Group.PATCHED),

    /// Random signals from space.
    SPACE_SIGNALS(Group.OTHER),

    /// A short bass for the sequencer.
    SEQUENCER_BASS(Group.OTHER),

    /// A soft melody that glides from note to note.
    SINGING_LEAD(Group.OTHER),

    /// A whistling wind.
    WIND(Group.OTHER),

    /// A bell made by the ring modulator.
    METAL_BELL(Group.OTHER),

    /// A siren that rises and falls.
    SIREN(Group.OTHER),

    /// A drum with a falling pitch.
    SYNTHETIC_DRUM(Group.OTHER),

    /// One oscillator, filter and envelope, to build a sound from.
    BASIC(Group.OTHER);

    /// What the sounds belong to. The sounds of a group follow each other.
    public enum Group {

        /// The album "Oxygène".
        OXYGENE,

        /// The album "Equinoxe".
        EQUINOXE,

        /// Sounds that show what cables are good for.
        PATCHED,

        /// No album.
        OTHER;

        /// {@return the name in the language of the user}
        public String title() {
            return Messages.format("library.group." + this);
        }
    }

    private final Group group;

    Sound(final Group group) {
        this.group = group;
    }

    /// {@return what the sound belongs to}
    public Group group() {
        return this.group;
    }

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
