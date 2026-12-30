package name.ulbricht.vco2.patch;

/// The controls of a device, and those all devices share. Every position is a number from 0 to 1; what it means is in
/// the [Scale].
public enum Control {

    /// Preamplifier gain.
    PREAMP_GAIN(Scale.LEVEL, 0.35, "Preamplifier gain"),

    /// Preamplifier range.
    PREAMP_RANGE(Scale.THREE_WAY_SWITCH, 0, "Preamplifier range"),

    /// Envelope follower: preamplifier.
    FOLLOWER_LEVEL(Scale.LEVEL, 0, "Envelope follower: preamplifier"),

    /// Ring modulator: VCO 1.
    RING_VCO1(Scale.LEVEL, 0, "Ring modulator: VCO 1"),

    /// Ring modulator: VCO 2.
    RING_VCO2(Scale.LEVEL, 0, "Ring modulator: VCO 2"),

    /// Ring modulator coupling.
    RING_DC(Scale.SWITCH, 0, "Ring modulator coupling"),

    /// VCO 1 initial frequency.
    VCO1_FREQUENCY(Scale.FREQUENCY, Scale.LOWEST_KEY, "VCO 1 initial frequency"),

    /// VCO 1 fine tune.
    VCO1_FINE(Scale.FINE_TUNE, 0.5, "VCO 1 fine tune"),

    /// VCO 1 range.
    VCO1_LOW(Scale.SWITCH, 0, "VCO 1 range"),

    /// VCO 1 FM: sample and hold.
    VCO1_FM_HOLD(Scale.LEVEL, 0, "VCO 1 FM: sample and hold"),

    /// VCO 1 FM: ADSR.
    VCO1_FM_ADSR(Scale.LEVEL, 0, "VCO 1 FM: ADSR"),

    /// VCO 1 FM: VCO 2.
    VCO1_FM_VCO2(Scale.LEVEL, 0, "VCO 1 FM: VCO 2"),

    /// VCO 2 initial frequency.
    VCO2_FREQUENCY(Scale.FREQUENCY, Scale.LOWEST_KEY, "VCO 2 initial frequency"),

    /// VCO 2 fine tune.
    VCO2_FINE(Scale.FINE_TUNE, 0.5, "VCO 2 fine tune"),

    /// VCO 2 pulse width.
    VCO2_WIDTH(Scale.PULSE_WIDTH, 0.5, "VCO 2 pulse width"),

    /// VCO 2 range.
    VCO2_LOW(Scale.SWITCH, 0, "VCO 2 range"),

    /// VCO 2 FM: sample and hold.
    VCO2_FM_HOLD(Scale.LEVEL, 0, "VCO 2 FM: sample and hold"),

    /// VCO 2 FM: ADSR.
    VCO2_FM_ADSR(Scale.LEVEL, 0, "VCO 2 FM: ADSR"),

    /// VCO 2 FM: VCO 1.
    VCO2_FM_VCO1(Scale.LEVEL, 0, "VCO 2 FM: VCO 1"),

    /// VCO 2 pulse width modulation: noise.
    VCO2_PWM(Scale.LEVEL, 0, "VCO 2 pulse width modulation: noise"),

    /// VCO 3 initial frequency.
    VCO3_FREQUENCY(Scale.FREQUENCY, Scale.LOWEST_KEY, "VCO 3 initial frequency"),

    /// VCO 3 fine tune.
    VCO3_FINE(Scale.FINE_TUNE, 0.5, "VCO 3 fine tune"),

    /// VCO 3 pulse width.
    VCO3_WIDTH(Scale.PULSE_WIDTH, 0.5, "VCO 3 pulse width"),

    /// VCO 3 range.
    VCO3_LOW(Scale.SWITCH, 0, "VCO 3 range"),

    /// VCO 3 FM: noise.
    VCO3_FM_NOISE(Scale.LEVEL, 0, "VCO 3 FM: noise"),

    /// VCO 3 FM: ADSR.
    VCO3_FM_ADSR(Scale.LEVEL, 0, "VCO 3 FM: ADSR"),

    /// VCO 3 FM: VCO 2.
    VCO3_FM_VCO2(Scale.LEVEL, 0, "VCO 3 FM: VCO 2"),

    /// VCF initial frequency.
    VCF_FREQUENCY(Scale.FREQUENCY, 0.5, "VCF initial frequency"),

    /// VCF fine tune.
    VCF_FINE(Scale.FINE_TUNE, 0.5, "VCF fine tune"),

    /// VCF resonance.
    VCF_RESONANCE(Scale.LEVEL, 0.2, "VCF resonance"),

    /// VCF: ring modulator.
    VCF_RING(Scale.LEVEL, 0, "VCF: ring modulator"),

    /// VCF: VCO 1.
    VCF_VCO1(Scale.LEVEL, 0, "VCF: VCO 1"),

    /// VCF: VCO 2.
    VCF_VCO2(Scale.LEVEL, 0, "VCF: VCO 2"),

    /// VCF: VCO 3.
    VCF_VCO3(Scale.LEVEL, 0, "VCF: VCO 3"),

    /// VCF: noise.
    VCF_NOISE(Scale.LEVEL, 0, "VCF: noise"),

    /// VCF control: ADSR.
    VCF_FM_ADSR(Scale.LEVEL, 0, "VCF control: ADSR"),

    /// VCF control: VCO 2.
    VCF_FM_VCO2(Scale.LEVEL, 0, "VCF control: VCO 2"),

    /// ADSR attack time.
    ADSR_ATTACK(Scale.ATTACK_TIME, 0.05, "ADSR attack time"),

    /// ADSR decay time.
    ADSR_DECAY(Scale.FALL_TIME, 0.4, "ADSR decay time"),

    /// ADSR sustain voltage.
    ADSR_SUSTAIN(Scale.LEVEL, 0.7, "ADSR sustain voltage"),

    /// ADSR release time.
    ADSR_RELEASE(Scale.FALL_TIME, 0.35, "ADSR release time"),

    /// AR attack time.
    AR_ATTACK(Scale.ATTACK_TIME, 0.1, "AR attack time"),

    /// AR release time.
    AR_RELEASE(Scale.FALL_TIME, 0.3, "AR release time"),

    /// Envelope gate source.
    GATE_KEYBOARD(Scale.SWITCH, 1, "Envelope gate source"),

    /// VCA initial gain.
    VCA_GAIN(Scale.LEVEL, 0, "VCA initial gain"),

    /// VCA: VCF.
    VCA_VCF(Scale.LEVEL, 0.8, "VCA: VCF"),

    /// VCA: ring modulator.
    VCA_RING(Scale.LEVEL, 0, "VCA: ring modulator"),

    /// VCA control: AR.
    VCA_AR(Scale.LEVEL, 0, "VCA control: AR"),

    /// VCA control: ADSR.
    VCA_ADSR(Scale.LEVEL, 1, "VCA control: ADSR"),

    /// Mixer: VCF.
    MIXER_VCF(Scale.LEVEL, 0, "Mixer: VCF"),

    /// Mixer: VCA.
    MIXER_VCA(Scale.LEVEL, 0.75, "Mixer: VCA"),

    /// Mixer: pan.
    MIXER_PAN(Scale.PAN, 0.5, "Mixer: pan"),

    /// Reverberator: left.
    REVERB_LEFT(Scale.LEVEL, 0.25, "Reverberator: left"),

    /// Reverberator: right.
    REVERB_RIGHT(Scale.LEVEL, 0.25, "Reverberator: right"),

    /// Left speaker.
    SPEAKER_LEFT(Scale.LEVEL, 0.6, "Left speaker"),

    /// Right speaker.
    SPEAKER_RIGHT(Scale.LEVEL, 0.6, "Right speaker"),

    /// Noise generator: color.
    NOISE_COLOR(Scale.LEVEL, 0.5, "Noise generator: color"),

    /// Noise generator: level.
    NOISE_LEVEL(Scale.LEVEL, 0, "Noise generator: level"),

    /// Voltage processor 1.
    PROCESSOR_1(Scale.LEVEL, 0, "Voltage processor 1"),

    /// Voltage processor 2.
    PROCESSOR_2(Scale.LEVEL, 0, "Voltage processor 2"),

    /// Voltage processor 3.
    PROCESSOR_3(Scale.LEVEL, 0, "Voltage processor 3"),

    /// Voltage processor: lag time.
    PROCESSOR_LAG(Scale.LAG_TIME, 0, "Voltage processor: lag time"),

    /// Sample and hold: level.
    HOLD_LEVEL(Scale.LEVEL, 0.5, "Sample and hold: level"),

    /// Internal clock: rate.
    HOLD_RATE(Scale.CLOCK_RATE, 0.4, "Internal clock: rate"),

    /// Keyboard: variable tone interval.
    KEYBOARD_INTERVAL(Scale.INTERVAL, 0.5, "Keyboard: variable tone interval"),

    /// Keyboard: tone interval mode.
    KEYBOARD_FIXED(Scale.SWITCH, 1, "Keyboard: tone interval mode"),

    /// Keyboard: tuning.
    KEYBOARD_TUNING(Scale.FINE_TUNE, 0.5, "Keyboard: tuning"),

    /// Keyboard: portamento.
    KEYBOARD_PORTAMENTO(Scale.LAG_TIME, 0, "Keyboard: portamento"),

    /// Strings.
    STRINGS_ON(Scale.SWITCH, 0, "Strings"),

    /// Strings: 16 feet.
    STRINGS_16(Scale.LEVEL, 0.35, "Strings: 16 feet"),

    /// Strings: 8 feet.
    STRINGS_8(Scale.LEVEL, 0.8, "Strings: 8 feet"),

    /// Strings: 4 feet.
    STRINGS_4(Scale.LEVEL, 0.45, "Strings: 4 feet"),

    /// Strings: attack time.
    STRINGS_ATTACK(Scale.ATTACK_TIME, 0.552, "Strings: attack time"),

    /// Strings: release time.
    STRINGS_RELEASE(Scale.FALL_TIME, 0.651, "Strings: release time"),

    /// Strings: ensemble.
    STRINGS_ENSEMBLE(Scale.LEVEL, 0.7, "Strings: ensemble"),

    /// Phaser.
    PHASER_ON(Scale.SWITCH, 0, "Phaser"),

    /// Phaser: rate.
    PHASER_RATE(Scale.PHASER_RATE, 0.252, "Phaser: rate"),

    /// Phaser: color.
    PHASER_COLOR(Scale.LEVEL, 0.65, "Phaser: color"),

    /// Tape echo.
    ECHO_ON(Scale.SWITCH, 0, "Tape echo"),

    /// Tape echo: time.
    ECHO_TIME(Scale.ECHO_TIME, 0.712, "Tape echo: time"),

    /// Tape echo: repeat.
    ECHO_REPEAT(Scale.LEVEL, 0.45, "Tape echo: repeat"),

    /// Tape echo: mix.
    ECHO_MIX(Scale.LEVEL, 0.35, "Tape echo: mix"),

    /// Rhythm.
    RHYTHM_ON(Scale.SWITCH, 0, "Rhythm"),

    /// Rhythm: swing.
    RHYTHM_SWING(Scale.SWITCH, 0, "Rhythm: swing"),

    /// Rhythm: rock.
    RHYTHM_ROCK(Scale.SWITCH, 1, "Rhythm: rock"),

    /// Rhythm: slow rock.
    RHYTHM_SLOW_ROCK(Scale.SWITCH, 1, "Rhythm: slow rock"),

    /// Rhythm: rhumba.
    RHYTHM_RHUMBA(Scale.SWITCH, 0, "Rhythm: rhumba"),

    /// Rhythm: bossa nova.
    RHYTHM_BOSSA_NOVA(Scale.SWITCH, 0, "Rhythm: bossa nova"),

    /// Rhythm: level.
    RHYTHM_LEVEL(Scale.LEVEL, 0.5, "Rhythm: level"),

    /// Tempo.
    TEMPO(Scale.TEMPO, (124 - 60) / 140.0, "Tempo"),

    /// Step 1.
    STEP_1(Scale.STEP, 0, "Step 1"),

    /// Step 2.
    STEP_2(Scale.STEP, 12 / 24.0, "Step 2"),

    /// Step 3.
    STEP_3(Scale.STEP, 7 / 24.0, "Step 3"),

    /// Step 4.
    STEP_4(Scale.STEP, 12 / 24.0, "Step 4"),

    /// Step 5.
    STEP_5(Scale.STEP, 3 / 24.0, "Step 5"),

    /// Step 6.
    STEP_6(Scale.STEP, 12 / 24.0, "Step 6"),

    /// Step 7.
    STEP_7(Scale.STEP, 7 / 24.0, "Step 7"),

    /// Step 8.
    STEP_8(Scale.STEP, 15 / 24.0, "Step 8"),

    /// Step 9.
    STEP_9(Scale.STEP, 0, "Step 9"),

    /// Step 10.
    STEP_10(Scale.STEP, 12 / 24.0, "Step 10"),

    /// Step 11.
    STEP_11(Scale.STEP, 7 / 24.0, "Step 11"),

    /// Step 12.
    STEP_12(Scale.STEP, 12 / 24.0, "Step 12"),

    /// Step 13.
    STEP_13(Scale.STEP, 10 / 24.0, "Step 13"),

    /// Step 14.
    STEP_14(Scale.STEP, 12 / 24.0, "Step 14"),

    /// Step 15.
    STEP_15(Scale.STEP, 7 / 24.0, "Step 15"),

    /// Step 16.
    STEP_16(Scale.STEP, 3 / 24.0, "Step 16"),

    /// Step 1 gate.
    GATE_1(Scale.SWITCH, 1, "Step 1 gate"),

    /// Step 2 gate.
    GATE_2(Scale.SWITCH, 1, "Step 2 gate"),

    /// Step 3 gate.
    GATE_3(Scale.SWITCH, 1, "Step 3 gate"),

    /// Step 4 gate.
    GATE_4(Scale.SWITCH, 1, "Step 4 gate"),

    /// Step 5 gate.
    GATE_5(Scale.SWITCH, 1, "Step 5 gate"),

    /// Step 6 gate.
    GATE_6(Scale.SWITCH, 1, "Step 6 gate"),

    /// Step 7 gate.
    GATE_7(Scale.SWITCH, 1, "Step 7 gate"),

    /// Step 8 gate.
    GATE_8(Scale.SWITCH, 1, "Step 8 gate"),

    /// Step 9 gate.
    GATE_9(Scale.SWITCH, 1, "Step 9 gate"),

    /// Step 10 gate.
    GATE_10(Scale.SWITCH, 1, "Step 10 gate"),

    /// Step 11 gate.
    GATE_11(Scale.SWITCH, 1, "Step 11 gate"),

    /// Step 12 gate.
    GATE_12(Scale.SWITCH, 1, "Step 12 gate"),

    /// Step 13 gate.
    GATE_13(Scale.SWITCH, 1, "Step 13 gate"),

    /// Step 14 gate.
    GATE_14(Scale.SWITCH, 1, "Step 14 gate"),

    /// Step 15 gate.
    GATE_15(Scale.SWITCH, 0, "Step 15 gate"),

    /// Step 16 gate.
    GATE_16(Scale.SWITCH, 1, "Step 16 gate"),

    /// Device.
    DEVICE_ON(Scale.SWITCH, 1, "Device"),

    /// Device: sequencer.
    DEVICE_SEQUENCED(Scale.SWITCH, 0, "Device: sequencer"),

    /// Device: level.
    DEVICE_LEVEL(Scale.LEVEL, 0.7, "Device: level"),

    /// Device: pan.
    DEVICE_PAN(Scale.PAN, 0.5, "Device: pan");

    private static final Control[] ALL = values();

    private final Scale scale;
    private final double initial;
    private final String label;

    Control(final Scale scale, final double initial, final String label) {
        this.scale = scale;
        this.initial = initial;
        this.label = label;
    }

    /// Returns the pitch control of a step of the sequencer.
    ///
    /// @param number the number of the step from 0
    /// @return the control
    public static Control step(final int number) {
        return ALL[STEP_1.ordinal() + number];
    }

    /// Returns the switch of a step of the sequencer that lets it sound.
    ///
    /// @param number the number of the step from 0
    /// @return the switch
    public static Control gate(final int number) {
        return ALL[GATE_1.ordinal() + number];
    }

    /// {@return whether all devices share this control: the rhythm and the tempo}
    public boolean isCommon() {
        return compareTo(RHYTHM_ON) >= 0 && compareTo(TEMPO) <= 0;
    }

    /// {@return whether this control sets the place of a device in the piece, and not its sound}
    public boolean isMixer() {
        return compareTo(DEVICE_ON) >= 0;
    }

    /// {@return what the positions mean}
    public Scale scale() {
        return this.scale;
    }

    /// {@return the position in a patch that does not mention this control}
    public double initial() {
        return this.initial;
    }

    /// {@return the name, in English like the print on the panel}
    public String label() {
        return this.label;
    }
}
