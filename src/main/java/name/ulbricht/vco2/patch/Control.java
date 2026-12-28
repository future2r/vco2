package name.ulbricht.vco2.patch;

/// The controls of the front panel. Every position is a number from 0 to 1; what it means is in the [Scale].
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

    /// Ring modulator: audio or DC.
    RING_DC(Scale.SWITCH, 0, "Ring modulator: audio or DC"),

    /// VCO 1 initial frequency.
    VCO1_FREQUENCY(Scale.FREQUENCY, Scale.LOWEST_KEY, "VCO 1 initial frequency"),

    /// VCO 1 fine tune.
    VCO1_FINE(Scale.FINE_TUNE, 0.5, "VCO 1 fine tune"),

    /// VCO 1: audio or low frequency.
    VCO1_LOW(Scale.SWITCH, 0, "VCO 1: audio or low frequency"),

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

    /// VCO 2: audio or low frequency.
    VCO2_LOW(Scale.SWITCH, 0, "VCO 2: audio or low frequency"),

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

    /// VCO 3: audio or low frequency.
    VCO3_LOW(Scale.SWITCH, 0, "VCO 3: audio or low frequency"),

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

    /// Envelope gate: sample and hold or keyboard.
    GATE_KEYBOARD(Scale.SWITCH, 1, "Envelope gate: sample and hold or keyboard"),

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

    /// Keyboard: tone interval.
    KEYBOARD_INTERVAL(Scale.INTERVAL, 0.5, "Keyboard: tone interval"),

    /// Keyboard: variable or fixed tone interval.
    KEYBOARD_FIXED(Scale.SWITCH, 1, "Keyboard: variable or fixed tone interval"),

    /// Keyboard: tuning.
    KEYBOARD_TUNING(Scale.FINE_TUNE, 0.5, "Keyboard: tuning"),

    /// Keyboard: portamento.
    KEYBOARD_PORTAMENTO(Scale.LAG_TIME, 0, "Keyboard: portamento");

    private final Scale scale;
    private final double initial;
    private final String label;

    Control(final Scale scale, final double initial, final String label) {
        this.scale = scale;
        this.initial = initial;
        this.label = label;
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
