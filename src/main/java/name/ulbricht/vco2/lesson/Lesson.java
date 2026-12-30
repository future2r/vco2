package name.ulbricht.vco2.lesson;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.library.Sound;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;
import name.ulbricht.vco2.patch.Scale;

/// The lessons of the introduction, in their order.
public enum Lesson {

    /// From the oscillator through the filter and the amplifier to the loudspeaker.
    SIGNAL_PATH(
            turn(basic(), Control.VCF_VCO3),
            turn(basic(), Control.VCA_VCF, Control.MIXER_VCA),
            turn(basic(), Control.VCA_GAIN)),

    /// Pitch, waveform and beating.
    OSCILLATOR(
            turn(bright(), Control.VCO3_FREQUENCY),
            turn(bright(), Control.VCF_VCO3, Control.VCF_VCO1),
            turn(bright().with(Control.VCF_VCO1, 0.5).with(Control.VCF_VCO3, 0.5), Control.VCO3_FINE),
            turn(bright().with(Control.VCF_VCO3, 0).with(Control.VCF_VCO2, 0.7), Control.VCO2_WIDTH)),

    /// Brightness, resonance and an envelope that moves the filter.
    FILTER(
            turn(bright(), Control.VCF_FREQUENCY),
            turn(bright().with(Control.VCF_RESONANCE, 0.8), Control.VCF_FREQUENCY, Control.VCF_RESONANCE),
            turn(basic().with(Control.VCF_FM_ADSR, 0).with(Control.VCF_FREQUENCY, 0.3).with(Control.VCF_RESONANCE, 0.5)
                    .with(Control.ADSR_DECAY, 0.55).with(Control.ADSR_SUSTAIN, 0.1),
                    Control.VCF_FM_ADSR, Control.ADSR_DECAY)),

    /// How the volume of a tone develops.
    ENVELOPE(
            turn(bright(), Control.AR_ATTACK, Control.AR_RELEASE),
            turn(bright().with(Control.VCA_AR, 0).with(Control.VCA_ADSR, 1).with(Control.ADSR_SUSTAIN, 1),
                    Control.ADSR_SUSTAIN, Control.ADSR_DECAY)),

    /// A slow oscillator that moves other modules.
    MOTION(
            turn(slowOscillator(), Control.VCO3_FM_VCO2, Control.VCO2_FREQUENCY),
            turn(slowOscillator().with(Control.VCF_FREQUENCY, 0.42).with(Control.VCF_RESONANCE, 0.6),
                    Control.VCF_FM_VCO2, Control.VCO2_FREQUENCY)),

    /// Noise as a sound and as a source of chance.
    NOISE(
            turn(noise(), Control.NOISE_COLOR),
            turn(noise().with(Control.NOISE_COLOR, 0.85).with(Control.VCF_RESONANCE, 0.85)
                    .with(Control.VCF_FREQUENCY, 0.45), Control.VCF_FREQUENCY),
            turn(bright().with(Control.VCF_VCO3, 0).with(Control.VCF_VCO1, 0.6).with(Control.NOISE_LEVEL, 1)
                    .with(Control.NOISE_COLOR, 1).with(Control.HOLD_LEVEL, 1).with(Control.HOLD_RATE, 0.65)
                    .with(Control.VCO1_FREQUENCY, 0.4), Control.VCO1_FM_HOLD, Control.HOLD_RATE)),

    /// Cables that replace the connections inside the instrument.
    CABLES(
            plug(withoutCables(Sound.STAIRCASE.patch()), Jack.VCO2_SAWTOOTH, Jack.HOLD_IN),
            turn(Sound.STAIRCASE.patch(), Control.VCO2_FREQUENCY, Control.HOLD_RATE, Control.VCO1_FM_HOLD),
            plug(Sound.STAIRCASE.patch().with(Control.VCF_FREQUENCY, 0.35).with(Control.VCF_RESONANCE, 0.7),
                    Jack.HOLD, Jack.VCF_FM_IN_1)),

    /// A sequence that plays on its own.
    SEQUENCER(
            sequence(evenSequence(), Control.TEMPO),
            sequence(monotone(), Control.STEP_5, Control.STEP_9, Control.STEP_13),
            sequence(evenSequence(), Control.GATE_2, Control.GATE_5, Control.GATE_8, Control.GATE_10,
                    Control.GATE_14),
            sequence(Sound.SEQUENCER_BASS.piece(), Control.VCF_FREQUENCY, Control.VCF_RESONANCE)),

    /// Chords, and what makes them wide.
    STRINGS(
            turn(strings(), Control.STRINGS_16, Control.STRINGS_8, Control.STRINGS_4),
            turn(strings(), Control.STRINGS_ATTACK, Control.STRINGS_RELEASE),
            turn(strings().with(Control.STRINGS_ATTACK, 0.6).with(Control.STRINGS_RELEASE, 0.65),
                    Control.STRINGS_ENSEMBLE, Control.PHASER_ON, Control.PHASER_RATE),
            turn(strings().with(Control.STRINGS_ENSEMBLE, 0.8).with(Control.PHASER_ON, 1),
                    Control.ECHO_ON, Control.ECHO_TIME, Control.ECHO_REPEAT)),

    /// From the basic sound to a lead of one's own.
    OWN_SOUND(
            turn(basic(), Control.VCF_VCO1, Control.VCO3_FINE),
            turn(twoOscillators(), Control.VCF_FREQUENCY, Control.VCF_RESONANCE, Control.VCF_FM_ADSR),
            turn(twoOscillators().with(Control.VCF_FREQUENCY, 0.45).with(Control.VCF_RESONANCE, 0.4)
                    .with(Control.VCF_FM_ADSR, 0.22), Control.AR_RELEASE, Control.REVERB_LEFT, Control.REVERB_RIGHT),
            turn(twoOscillators().with(Control.VCF_FREQUENCY, 0.45).with(Control.VCF_RESONANCE, 0.4)
                    .with(Control.VCF_FM_ADSR, 0.22).with(Control.AR_RELEASE, 0.45).with(Control.REVERB_LEFT, 0.5)
                    .with(Control.REVERB_RIGHT, 0.5))),

    /// Several devices that play together, up to a recording.
    WHOLE_PIECE(
            play(bassAndStrings(Set.of()), 1, List.of(), Place.DEVICE),
            play(bassAndStrings(Set.of()), 1, List.of(), Place.HOLD),
            play(bassAndStrings(chord()), 1, List.of(marks(1, Control.DEVICE_LEVEL, Control.DEVICE_PAN),
                    marks(0, Control.DEVICE_ON))),
            play(bassAndStrings(chord()), 1, List.of(marks(1, Control.RHYTHM_ON, Control.TEMPO)), Place.RHYTHMS),
            play(bassAndStrings(chord()).with(Control.RHYTHM_ON, 1)
                    .with(2, new Device("", Sound.OXYGENE_LEAD.patch())), 2, List.of(), Place.RECORD));

    private final List<Exercise> exercises;

    Lesson(final Exercise... exercises) {
        this.exercises = List.of(exercises);
    }

    private static Exercise turn(final Patch start, final Control... controls) {
        return new Exercise(Piece.of(start), 0, List.of(marks(0, controls)), Set.of(), false);
    }

    private static Exercise sequence(final Piece start, final Control... controls) {
        return new Exercise(start, 0, List.of(marks(0, controls)), Set.of(Place.START), true);
    }

    /// Plays the keys of a device while the sequencer of another one runs.
    private static Exercise play(final Piece start, final int device, final List<Marks> marks,
            final Place... places) {
        final var all = EnumSet.of(Place.START, places);
        return new Exercise(start, device, marks, all, false);
    }

    private static Marks marks(final int device, final Control... controls) {
        return new Marks(device, Set.of(controls), Set.of());
    }

    private static Exercise plug(final Patch start, final Jack... jacks) {
        return new Exercise(Piece.of(start), 0, List.of(new Marks(Set.of(), Set.of(jacks))), Set.of(), false);
    }

    private static Patch basic() {
        return Sound.BASIC.patch();
    }

    /// The basic sound with a filter that stands still and lets almost everything through.
    private static Patch bright() {
        return basic().with(Control.VCF_FM_ADSR, 0).with(Control.VCF_FREQUENCY, 0.7);
    }

    /// The basic sound with VCO 2 swinging about 5 times per second, not yet connected with anything.
    private static Patch slowOscillator() {
        return bright().with(Control.VCO2_LOW, 1).with(Control.VCO2_FREQUENCY, 0.74);
    }

    private static Patch noise() {
        return bright().with(Control.VCF_VCO3, 0).with(Control.VCF_NOISE, 0.8).with(Control.NOISE_LEVEL, 1);
    }

    private static Patch twoOscillators() {
        return basic().with(Control.VCF_VCO1, 0.5).with(Control.VCF_VCO3, 0.6).with(Control.VCO3_FINE, 0.52);
    }

    /// The bass of the library without its pauses.
    private static Piece evenSequence() {
        var piece = Sound.SEQUENCER_BASS.piece();
        for (var step = 0; step < Engine.STEPS; step++) {
            piece = piece.with(Control.gate(step), 1);
        }
        return piece;
    }

    private static Piece monotone() {
        var piece = evenSequence();
        for (var step = 0; step < Engine.STEPS; step++) {
            piece = piece.with(Control.step(step), 0);
        }
        return piece;
    }

    /// Strings with one octave and without any effect. They come and go quickly.
    private static Patch strings() {
        return Sound.OXYGENE_STRINGS.patch().with(Control.STRINGS_16, 0).with(Control.STRINGS_4, 0)
                .with(Control.STRINGS_ATTACK, 0.3).with(Control.STRINGS_RELEASE, 0.4)
                .with(Control.STRINGS_ENSEMBLE, 0).with(Control.PHASER_ON, 0).with(Control.ECHO_ON, 0);
    }

    /// A bass on the first device and strings on the second one. The bass has only the root and the fifth of C, so that
    /// all chords of the white keys fit. One rhythm is selected.
    private static Piece bassAndStrings(final Set<Integer> chord) {
        final var semitones = List.of(0, 0, 12, 0, 0, 7, 0, 12, 0, 0, 12, 0, 7, 0, 12, 7);
        var piece = Sound.SEQUENCER_BASS.piece().with(Control.RHYTHM_SLOW_ROCK, 0);
        for (var step = 0; step < Engine.STEPS; step++) {
            piece = piece.with(Control.step(step), Scale.STEP.toPosition(semitones.get(step)));
        }
        return piece.with(1, new Device("", Sound.OXYGENE_STRINGS.patch(), chord));
    }

    /// The chord of the letters A, D and G.
    private static Set<Integer> chord() {
        return Set.of(60, 64, 67);
    }

    private static Patch withoutCables(final Patch patch) {
        return new Patch(patch.positions(), Map.of());
    }

    /// {@return the name in the language of the user}
    public String title() {
        return Messages.format("lesson." + this + ".title");
    }

    /// {@return the number of steps}
    public int size() {
        return this.exercises.size();
    }

    /// {@return the first step}
    public LessonStep first() {
        return new LessonStep(this, 0);
    }

    /// Returns what is tried out in a step.
    ///
    /// @param index the position of the step, from 0
    /// @return the exercise
    Exercise exercise(final int index) {
        return this.exercises.get(index);
    }

    /// What is tried out in a step.
    ///
    /// @param start     the piece to start with
    /// @param device    the number of the device the keys play
    /// @param marks     the controls to move and the jacks to use
    /// @param places    what else to operate
    /// @param sequenced whether only the sequencer plays, instead of the keyboard
    record Exercise(Piece start, int device, List<Marks> marks, Set<Place> places, boolean sequenced) {
    }
}
