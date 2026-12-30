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
    OXYGENE_LEAD(Group.JARRE, Play.KEYS),

    /// The waves of "Oxygène 6".
    OXYGENE_WAVES(Group.JARRE, Play.KEYS),

    /// The strings that lie under the whole of "Oxygène".
    OXYGENE_STRINGS(Group.JARRE, Play.KEYS),

    /// A sequence in the manner of "Equinoxe".
    EQUINOXE_SEQUENCE(Group.JARRE, Play.SEQUENCER),

    /// The strings of "Equinoxe 1".
    EQUINOXE_STRINGS(Group.JARRE, Play.KEYS),

    /// Rain and falling drops.
    EQUINOXE_RAIN(Group.JARRE, Play.ITSELF),

    /// The short tone of "Popcorn".
    POPCORN(Group.FAMOUS, Play.KEYS),

    /// A fast sequence in the manner of "On the Run".
    ON_THE_RUN(Group.FAMOUS, Play.SEQUENCER),

    /// A pulsing sequence through the phaser.
    PULSTAR(Group.FAMOUS, Play.SEQUENCER),

    /// A cutting, gliding melody.
    SUPERNATURE(Group.FAMOUS, Play.KEYS),

    /// A singing melody over strings.
    MAGIC_FLY(Group.FAMOUS, Play.KEYS),

    /// A bass that the echo doubles.
    I_FEEL_LOVE(Group.FAMOUS, Play.SEQUENCER),

    /// A galloping bass.
    CHASE(Group.FAMOUS, Play.SEQUENCER),

    /// A short, crisp melody.
    AXEL_F(Group.FAMOUS, Play.KEYS),

    /// A calm, rolling bass under strings.
    CROCKETTS_THEME(Group.FAMOUS, Play.SEQUENCER),

    /// A sequence whose filter opens slowly, over low strings.
    STRANGER_THINGS(Group.FAMOUS, Play.SEQUENCER),

    /// Random signals from space.
    SPACE_SIGNALS(Group.EFFECTS, Play.ITSELF),

    /// A whistling wind.
    WIND(Group.EFFECTS, Play.KEYS),

    /// A siren that rises and falls.
    SIREN(Group.EFFECTS, Play.ITSELF),

    /// A tone that climbs in steps.
    STAIRCASE(Group.PATCHED, Play.ITSELF),

    /// A tone that alternates with its fifth.
    TRILL(Group.PATCHED, Play.KEYS),

    /// A tone as if played backwards.
    REVERSED(Group.PATCHED, Play.KEYS),

    /// A pad whose pulse gets wider and narrower.
    PULSATING(Group.PATCHED, Play.KEYS),

    /// A rotor.
    HELICOPTER(Group.PATCHED, Play.ITSELF),

    /// One oscillator, filter and envelope, to build a sound from.
    BASIC(Group.BASICS, Play.KEYS),

    /// A short bass for the sequencer.
    SEQUENCER_BASS(Group.BASICS, Play.SEQUENCER),

    /// A soft melody that glides from note to note.
    SINGING_LEAD(Group.BASICS, Play.KEYS),

    /// A bell made by the ring modulator.
    METAL_BELL(Group.BASICS, Play.KEYS),

    /// A drum with a falling pitch.
    SYNTHETIC_DRUM(Group.BASICS, Play.KEYS);

    /// What the sounds belong to. The sounds of a group follow each other.
    public enum Group {

        /// The albums "Oxygène" and "Equinoxe" by Jean-Michel Jarre.
        JARRE,

        /// Well-known tracks, ordered by year.
        FAMOUS,

        /// Noises instead of tones.
        EFFECTS,

        /// Sounds that show what cables are good for.
        PATCHED,

        /// Sounds without a model, to build on.
        BASICS;

        /// {@return the name in the language of the user}
        public String title() {
            return Messages.format("library.group." + this);
        }
    }

    /// What makes a sound be heard.
    public enum Play {

        /// The keyboard.
        KEYS,

        /// The sequencer; the keyboard plays the sound as well.
        SEQUENCER,

        /// Nothing: it plays as soon as it is loaded.
        ITSELF;

        /// {@return the name in the language of the user}
        public String title() {
            return Messages.format("library.play." + this);
        }
    }

    private final Group group;
    private final Play play;

    Sound(final Group group, final Play play) {
        this.group = group;
        this.play = play;
    }

    /// {@return what the sound belongs to}
    public Group group() {
        return this.group;
    }

    /// {@return what makes the sound be heard}
    public Play play() {
        return this.play;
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
