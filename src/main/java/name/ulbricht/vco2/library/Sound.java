package name.ulbricht.vco2.library;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Contents;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.PatchFormat;
import name.ulbricht.vco2.patch.PatchFormatException;
import name.ulbricht.vco2.patch.Piece;

/// The sounds of the library. Each one is a file beside this class; its texts are in the messages.
///
/// They are starting points to turn on from: the original settings are not known.
public enum Sound {

    /// A piece in the manner of "Equinoxe": a sequence, strings, rain and a melody.
    EQUINOXE(Group.PIECES, Play.SEQUENCER,
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.ADSR_DECAY, Control.ADSR_SUSTAIN),
            turned(Control.VCF_RESONANCE),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_REPEAT),
            turned(1, Control.STRINGS_ENSEMBLE, Control.PHASER_ON, Control.PHASER_RATE),
            new Marks(2, Set.of(Control.GATE_KEYBOARD, Control.HOLD_RATE), Set.of(Jack.HOLD, Jack.GATE_IN)),
            turned(3, Control.VCO1_FREQUENCY, Control.VCO3_FREQUENCY),
            turned(3, Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_REPEAT)),

    /// A galloping bass under strings and a melody.
    CHASE(Group.PIECES, Play.SEQUENCER,
            turned(Control.GATE_2, Control.GATE_6, Control.GATE_10, Control.GATE_14),
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.ADSR_SUSTAIN),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCF_FM_VCO2),
            turned(1, Control.STRINGS_ENSEMBLE, Control.PHASER_ON, Control.PHASER_RATE),
            turned(2, Control.VCF_RESONANCE, Control.VCF_FM_ADSR),
            turned(2, Control.ECHO_ON, Control.ECHO_TIME)),

    /// A calm, rolling bass under strings and a bell.
    CROCKETTS_THEME(Group.PIECES, Play.SEQUENCER,
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.ADSR_DECAY),
            turned(Control.TEMPO),
            turned(1, Control.STRINGS_ON, Control.MIXER_VCA, Control.STRINGS_ENSEMBLE),
            turned(2, Control.VCF_RING, Control.RING_VCO1, Control.RING_VCO2, Control.VCO2_FREQUENCY),
            turned(2, Control.ECHO_ON, Control.ECHO_TIME)),

    /// A short, crisp melody over a bass, a marimba and strings.
    AXEL_F(Group.PIECES, Play.SEQUENCER,
            plugged(Jack.VCO1_SAWTOOTH, Jack.VCF_IN_2),
            turned(Control.VCO3_FINE),
            turned(Control.VCF_FM_ADSR, Control.ADSR_DECAY, Control.ADSR_SUSTAIN),
            turned(Control.AR_RELEASE, Control.ECHO_MIX, Control.REVERB_LEFT, Control.REVERB_RIGHT),
            turned(1, Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FREQUENCY),
            turned(2, Control.VCF_RESONANCE, Control.VCF_FM_ADSR, Control.ADSR_SUSTAIN),
            turned(3, Control.STRINGS_16, Control.STRINGS_ENSEMBLE)),

    /// The melody of "Oxygène 4".
    OXYGENE_LEAD(Group.JARRE, Play.KEYS,
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCO1_FM_VCO2, Control.VCO3_FM_VCO2),
            turned(Control.KEYBOARD_PORTAMENTO),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// The waves of "Oxygène 6".
    OXYGENE_WAVES(Group.JARRE, Play.KEYS,
            turned(Control.VCF_NOISE, Control.NOISE_LEVEL, Control.NOISE_COLOR),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCF_FM_VCO2),
            turned(Control.AR_ATTACK, Control.AR_RELEASE),
            turned(Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// The strings that lie under the whole of "Oxygène".
    OXYGENE_STRINGS(Group.JARRE, Play.KEYS,
            turned(Control.STRINGS_ON, Control.MIXER_VCA),
            turned(Control.STRINGS_ATTACK, Control.STRINGS_RELEASE),
            turned(Control.STRINGS_ENSEMBLE, Control.PHASER_ON, Control.PHASER_RATE),
            turned(Control.ECHO_ON, Control.ECHO_TIME)),

    /// The strings of "Equinoxe 1".
    EQUINOXE_STRINGS(Group.JARRE, Play.KEYS,
            turned(Control.STRINGS_ON, Control.MIXER_VCA),
            turned(Control.STRINGS_4, Control.STRINGS_16),
            turned(Control.STRINGS_ENSEMBLE, Control.PHASER_ON, Control.PHASER_RATE),
            turned(Control.STRINGS_ATTACK, Control.STRINGS_RELEASE)),

    /// Rain and falling drops.
    EQUINOXE_RAIN(Group.JARRE, Play.ITSELF,
            turned(Control.VCF_NOISE, Control.NOISE_LEVEL, Control.VCF_RESONANCE),
            new Marks(Set.of(Control.VCF_FM_ADSR, Control.HOLD_LEVEL), Set.of(Jack.HOLD, Jack.VCF_FM_IN_1)),
            new Marks(Set.of(Control.GATE_KEYBOARD, Control.HOLD_RATE), Set.of(Jack.GATE_IN)),
            new Marks(Set.of(Control.MIXER_VCF), Set.of(Jack.NOISE, Jack.MIXER_IN_1))),

    /// The short tone of "Popcorn".
    POPCORN(Group.FAMOUS, Play.KEYS,
            turned(Control.VCF_VCO1),
            turned(Control.VCF_RESONANCE, Control.VCF_FM_ADSR, Control.ADSR_DECAY),
            new Marks(Set.of(Control.ADSR_SUSTAIN), Set.of(Jack.ADSR, Jack.VCA_LINEAR_IN))),

    /// A fast sequence in the manner of "On the Run".
    ON_THE_RUN(Group.FAMOUS, Play.SEQUENCER,
            turned(Control.TEMPO),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCF_FM_VCO2),
            turned(Control.VCF_RESONANCE),
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE)),

    /// A pulsing sequence through the phaser.
    PULSTAR(Group.FAMOUS, Play.SEQUENCER,
            turned(Control.VCO1_FREQUENCY, Control.VCO3_FREQUENCY, Control.VCF_VCO1, Control.VCF_VCO3),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.VCF_RESONANCE),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCF_FM_VCO2),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_REPEAT)),

    /// A cutting, gliding melody.
    SUPERNATURE(Group.FAMOUS, Play.KEYS,
            plugged(Jack.VCO1_SAWTOOTH, Jack.VCF_IN_2),
            turned(Control.VCF_RESONANCE, Control.VCF_FM_ADSR, Control.ADSR_DECAY),
            turned(Control.KEYBOARD_PORTAMENTO),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCO1_FM_VCO2, Control.VCO3_FM_VCO2),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_REPEAT)),

    /// A singing melody over strings.
    MAGIC_FLY(Group.FAMOUS, Play.KEYS,
            turned(Control.VCF_VCO1, Control.VCF_VCO3),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCO1_FM_VCO2, Control.VCO3_FM_VCO2),
            turned(Control.KEYBOARD_PORTAMENTO),
            turned(Control.STRINGS_ON, Control.STRINGS_8, Control.STRINGS_4, Control.STRINGS_16),
            turned(Control.ECHO_ON, Control.ECHO_REPEAT, Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// A bass that the echo doubles.
    I_FEEL_LOVE(Group.FAMOUS, Play.SEQUENCER,
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.ADSR_DECAY),
            turned(Control.ADSR_SUSTAIN, Control.AR_RELEASE),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_MIX)),

    /// A sequence whose filter opens slowly, over low strings.
    STRANGER_THINGS(Group.FAMOUS, Play.SEQUENCER,
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCF_FM_VCO2),
            new Marks(Set.of(Control.VCO3_FREQUENCY), Set.of(Jack.VCO1_SAWTOOTH, Jack.VCF_IN_2)),
            turned(Control.TEMPO, Control.AR_RELEASE),
            turned(Control.STRINGS_ON, Control.STRINGS_16, Control.STRINGS_4),
            turned(Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// Random signals from space.
    SPACE_SIGNALS(Group.EFFECTS, Play.ITSELF,
            turned(Control.VCO1_FM_HOLD, Control.VCO2_FM_HOLD, Control.HOLD_RATE),
            new Marks(Set.of(Control.VCF_FM_ADSR, Control.VCF_RESONANCE), Set.of(Jack.HOLD, Jack.VCF_FM_IN_1)),
            turned(Control.RING_VCO1, Control.RING_VCO2, Control.VCF_RING),
            turned(Control.GATE_KEYBOARD),
            turned(Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// A whistling wind.
    WIND(Group.EFFECTS, Play.KEYS,
            turned(Control.VCF_NOISE, Control.NOISE_LEVEL, Control.VCF_RESONANCE),
            new Marks(Set.of(Control.PROCESSOR_LAG, Control.HOLD_RATE), Set.of(Jack.HOLD, Jack.PROCESSOR_IN_7)),
            new Marks(Set.of(Control.VCF_FM_ADSR), Set.of(Jack.LAG, Jack.VCF_FM_IN_1)),
            turned(Control.AR_ATTACK, Control.AR_RELEASE)),

    /// A siren that rises and falls.
    SIREN(Group.EFFECTS, Play.ITSELF,
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCO1_FM_VCO2),
            turned(Control.VCF_VCO1, Control.VCF_FREQUENCY),
            turned(Control.VCA_GAIN),
            turned(Control.ECHO_ON, Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// A tone that climbs in steps.
    STAIRCASE(Group.PATCHED, Play.ITSELF,
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY),
            new Marks(Set.of(Control.HOLD_RATE), Set.of(Jack.VCO2_SAWTOOTH, Jack.HOLD_IN)),
            turned(Control.VCO1_FM_HOLD),
            turned(Control.GATE_KEYBOARD)),

    /// A tone that alternates with its fifth.
    TRILL(Group.PATCHED, Play.KEYS,
            plugged(Jack.SWITCH, Jack.VCO1_FM_IN_1),
            new Marks(Set.of(Control.PROCESSOR_3), Set.of(Jack.INVERTER_2, Jack.SWITCH_IN_A)),
            turned(Control.VCO1_FM_HOLD),
            turned(Control.HOLD_RATE)),

    /// A tone as if played backwards.
    REVERSED(Group.PATCHED, Play.KEYS,
            turned(Control.AR_ATTACK, Control.AR_RELEASE),
            plugged(Jack.ADSR, Jack.PROCESSOR_IN_5),
            new Marks(Set.of(Control.VCF_FM_ADSR, Control.ADSR_DECAY), Set.of(Jack.INVERTER_2, Jack.VCF_FM_IN_1)),
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCO3_FINE)),

    /// A pad whose pulse gets wider and narrower.
    PULSATING(Group.PATCHED, Play.KEYS,
            turned(Control.VCO1_LOW, Control.VCO1_FREQUENCY),
            new Marks(Set.of(Control.PROCESSOR_LAG), Set.of(Jack.VCO1_SQUARE, Jack.PROCESSOR_IN_7)),
            new Marks(Set.of(Control.VCO2_PWM, Control.VCF_VCO2), Set.of(Jack.LAG, Jack.VCO2_PWM_IN)),
            turned(Control.VCF_VCO3, Control.VCO3_FREQUENCY),
            turned(Control.AR_ATTACK, Control.AR_RELEASE, Control.REVERB_LEFT, Control.REVERB_RIGHT)),

    /// A rotor.
    HELICOPTER(Group.PATCHED, Play.ITSELF,
            turned(Control.VCF_NOISE, Control.NOISE_LEVEL, Control.NOISE_COLOR),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY),
            plugged(Jack.VCO2_SAWTOOTH, Jack.PROCESSOR_IN_5),
            plugged(Jack.INVERTER_2, Jack.VCF_FM_IN_1, Jack.VCA_LINEAR_IN),
            turned(Control.MIXER_VCF)),

    /// One oscillator, filter and envelope, to build a sound from.
    BASIC(Group.BASICS, Play.KEYS,
            turned(Control.VCF_VCO3),
            turned(Control.VCF_FM_ADSR),
            turned(Control.VCA_VCF, Control.VCA_AR, Control.MIXER_VCA)),

    /// A short bass for the sequencer.
    SEQUENCER_BASS(Group.BASICS, Play.SEQUENCER,
            turned(Control.VCO1_FREQUENCY, Control.VCO3_FREQUENCY, Control.VCF_VCO1, Control.VCF_VCO3),
            turned(Control.VCF_FREQUENCY, Control.VCF_FM_ADSR, Control.ADSR_DECAY, Control.ADSR_SUSTAIN),
            turned(Control.AR_RELEASE, Control.REVERB_LEFT, Control.REVERB_RIGHT),
            turned(Control.GATE_2, Control.GATE_5, Control.GATE_8, Control.GATE_10, Control.GATE_14)),

    /// A soft melody that glides from note to note.
    SINGING_LEAD(Group.BASICS, Play.KEYS,
            turned(Control.VCF_VCO1, Control.VCF_VCO3, Control.VCF_FREQUENCY),
            turned(Control.KEYBOARD_PORTAMENTO),
            turned(Control.ADSR_ATTACK, Control.AR_ATTACK, Control.AR_RELEASE),
            turned(Control.VCO2_LOW, Control.VCO2_FREQUENCY, Control.VCO1_FM_VCO2, Control.VCO3_FM_VCO2),
            turned(Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_MIX)),

    /// A bell made by the ring modulator.
    METAL_BELL(Group.BASICS, Play.KEYS,
            turned(Control.RING_VCO1, Control.RING_VCO2, Control.VCF_RING),
            turned(Control.VCO1_FREQUENCY, Control.VCO2_FREQUENCY),
            turned(Control.ADSR_ATTACK, Control.ADSR_DECAY, Control.ADSR_SUSTAIN, Control.ADSR_RELEASE),
            plugged(Jack.ADSR, Jack.VCA_LINEAR_IN)),

    /// A drum with a falling pitch.
    SYNTHETIC_DRUM(Group.BASICS, Play.KEYS,
            new Marks(Set.of(Control.VCF_VCO2), Set.of(Jack.VCO2_SINE, Jack.VCF_IN_3)),
            turned(Control.VCO2_FM_ADSR, Control.ADSR_DECAY),
            new Marks(Set.of(Control.ADSR_SUSTAIN), Set.of(Jack.ADSR, Jack.VCA_LINEAR_IN)));

    /// What the sounds belong to. The sounds of a group follow each other.
    public enum Group {

        /// Pieces for several devices.
        PIECES,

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
    private final List<Marks> explained;

    Sound(final Group group, final Play play, final Marks... explained) {
        this.group = group;
        this.play = play;
        this.explained = List.of(explained);
    }

    private static Marks turned(final Control... controls) {
        return turned(0, controls);
    }

    private static Marks turned(final int device, final Control... controls) {
        return new Marks(device, Set.of(controls), Set.of());
    }

    private static Marks plugged(final Jack... jacks) {
        return new Marks(Set.of(), Set.of(jacks));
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

    /// {@return the explanation how the sound is made}
    public List<Point> points() {
        return IntStream.range(0, this.explained.size())
                .mapToObj(index -> new Point(this, index, this.explained.get(index))).toList();
    }

    private String text(final String kind) {
        return Messages.format("sound." + this + "." + kind);
    }

    /// {@return whether it is a piece for several devices, and not a sound or a sequence for one of them}
    public boolean isPiece() {
        return this.group == Group.PIECES;
    }

    /// {@return the patch of the first device}
    public Patch patch() {
        return switch (load()) {
            case final Patch patch -> patch;
            case final Piece piece -> piece.device(0).patch();
        };
    }

    /// {@return the whole piece; a sound is its first device. Devices without a purpose are switched off and hold the
    /// basic sound}
    public Piece piece() {
        final var piece = switch (load()) {
            case final Patch patch -> Piece.of(patch);
            case final Piece whole -> whole;
        };
        final var several = piece.devices().stream().filter(Device::isOn).count() > 1;
        return complete(piece, number -> several ? text("device." + (number + 1)) : title());
    }

    /// Gives the devices of a piece a name, and those without a purpose the basic sound.
    ///
    /// @param piece the piece
    /// @param name  the name of the devices that play
    /// @return the new piece
    public static Piece complete(final Piece piece, final String name) {
        return complete(piece, _ -> name);
    }

    /// Gives the devices of a piece names, and those without a purpose the basic sound.
    ///
    /// @param piece the piece
    /// @param names returns the name of a device that plays; gets its number from 0
    /// @return the new piece
    public static Piece complete(final Piece piece, final IntFunction<String> names) {
        final var spare = spare();
        return new Piece(IntStream.range(0, Piece.DEVICES).mapToObj(number -> {
            final var device = piece.device(number);
            return device.isOn() ? device.withName(names.apply(number)) : spare;
        }).toList(), piece.common());
    }

    /// {@return a device that waits for a sound: switched off, with the basic sound}
    public static Device spare() {
        return new Device(BASIC.title(), BASIC.patch().with(Control.DEVICE_ON, 0));
    }

    private Contents load() {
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
