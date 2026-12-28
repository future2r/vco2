package name.ulbricht.vco2.patch;

import java.util.Optional;

/// The jacks of the front panel. An input is wired inside to an output, its source, until a cable is plugged in.
public enum Jack {

    /// +10 V, a voltage inside the instrument without a jack.
    TEN_VOLTS("+10 V"),

    /// Keyboard CV output.
    KEYBOARD_CV("Keyboard CV output"),

    /// Gate output.
    GATE("Gate output"),

    /// Trigger output.
    TRIGGER("Trigger output"),

    /// Preamplifier output.
    PREAMP("Preamplifier output"),

    /// Envelope follower output.
    FOLLOWER("Envelope follower output"),

    /// Ring modulator output.
    RING("Ring modulator output"),

    /// VCO 1 sawtooth.
    VCO1_SAWTOOTH("VCO 1 sawtooth"),

    /// VCO 1 square.
    VCO1_SQUARE("VCO 1 square"),

    /// VCO 2 triangle.
    VCO2_TRIANGLE("VCO 2 triangle"),

    /// VCO 2 sawtooth.
    VCO2_SAWTOOTH("VCO 2 sawtooth"),

    /// VCO 2 sine.
    VCO2_SINE("VCO 2 sine"),

    /// VCO 2 pulse.
    VCO2_PULSE("VCO 2 pulse"),

    /// VCO 3 sawtooth.
    VCO3_SAWTOOTH("VCO 3 sawtooth"),

    /// VCO 3 pulse.
    VCO3_PULSE("VCO 3 pulse"),

    /// VCF output.
    VCF("VCF output"),

    /// ADSR output.
    ADSR("ADSR output"),

    /// AR output.
    AR("AR output"),

    /// VCA output.
    VCA("VCA output"),

    /// Mixer channel 1.
    MIXER_CHANNEL_1("Mixer channel 1"),

    /// Mixer channel 2.
    MIXER_CHANNEL_2("Mixer channel 2"),

    /// Mixer output.
    MIXER("Mixer output"),

    /// Left output.
    LEFT("Left output"),

    /// Right output.
    RIGHT("Right output"),

    /// Reverberator output.
    REVERB("Reverberator output"),

    /// Noise generator output.
    NOISE("Noise generator output"),

    /// Inverter 1 output.
    INVERTER_1("Inverter 1 output"),

    /// Inverter 2 output.
    INVERTER_2("Inverter 2 output"),

    /// Lag output.
    LAG("Lag output"),

    /// Internal clock output.
    CLOCK("Internal clock output"),

    /// Sample and hold output.
    HOLD("Sample and hold output"),

    /// Electronic switch C.
    SWITCH("Electronic switch C"),

    /// Multiple output 1.
    MULTIPLE_1("Multiple output 1"),

    /// Multiple output 2.
    MULTIPLE_2("Multiple output 2"),

    /// Multiple output 3.
    MULTIPLE_3("Multiple output 3"),

    /// Preamplifier input.
    PREAMP_IN(null, "Preamplifier input"),

    /// Envelope follower input.
    FOLLOWER_IN(PREAMP, "Envelope follower input"),

    /// Ring modulator input 1.
    RING_IN_1(VCO1_SAWTOOTH, "Ring modulator input 1"),

    /// Ring modulator input 2.
    RING_IN_2(VCO2_SINE, "Ring modulator input 2"),

    /// VCO 1 keyboard CV.
    VCO1_KEYBOARD_IN(KEYBOARD_CV, "VCO 1 keyboard CV"),

    /// VCO 1 FM input 1.
    VCO1_FM_IN_1(HOLD, "VCO 1 FM input 1"),

    /// VCO 1 FM input 2.
    VCO1_FM_IN_2(ADSR, "VCO 1 FM input 2"),

    /// VCO 1 FM input 3.
    VCO1_FM_IN_3(VCO2_SINE, "VCO 1 FM input 3"),

    /// VCO 2 keyboard CV.
    VCO2_KEYBOARD_IN(KEYBOARD_CV, "VCO 2 keyboard CV"),

    /// VCO 2 FM input 1.
    VCO2_FM_IN_1(HOLD, "VCO 2 FM input 1"),

    /// VCO 2 FM input 2.
    VCO2_FM_IN_2(ADSR, "VCO 2 FM input 2"),

    /// VCO 2 FM input 3.
    VCO2_FM_IN_3(VCO1_SQUARE, "VCO 2 FM input 3"),

    /// VCO 2 pulse width modulation input.
    VCO2_PWM_IN(NOISE, "VCO 2 pulse width modulation input"),

    /// VCO 3 keyboard CV.
    VCO3_KEYBOARD_IN(KEYBOARD_CV, "VCO 3 keyboard CV"),

    /// VCO 3 FM input 1.
    VCO3_FM_IN_1(NOISE, "VCO 3 FM input 1"),

    /// VCO 3 FM input 2.
    VCO3_FM_IN_2(ADSR, "VCO 3 FM input 2"),

    /// VCO 3 FM input 3.
    VCO3_FM_IN_3(VCO2_SINE, "VCO 3 FM input 3"),

    /// VCF audio input 1.
    VCF_IN_1(RING, "VCF audio input 1"),

    /// VCF audio input 2.
    VCF_IN_2(VCO1_SQUARE, "VCF audio input 2"),

    /// VCF audio input 3.
    VCF_IN_3(VCO2_PULSE, "VCF audio input 3"),

    /// VCF audio input 4.
    VCF_IN_4(VCO3_SAWTOOTH, "VCF audio input 4"),

    /// VCF audio input 5.
    VCF_IN_5(NOISE, "VCF audio input 5"),

    /// VCF keyboard CV.
    VCF_KEYBOARD_IN(KEYBOARD_CV, "VCF keyboard CV"),

    /// VCF control input 1.
    VCF_FM_IN_1(ADSR, "VCF control input 1"),

    /// VCF control input 2.
    VCF_FM_IN_2(VCO2_SINE, "VCF control input 2"),

    /// Envelope gate input.
    GATE_IN(CLOCK, "Envelope gate input"),

    /// VCA audio input 1.
    VCA_IN_1(VCF, "VCA audio input 1"),

    /// VCA audio input 2.
    VCA_IN_2(RING, "VCA audio input 2"),

    /// VCA control input, linear.
    VCA_LINEAR_IN(AR, "VCA control input, linear"),

    /// VCA control input, exponential.
    VCA_EXPONENTIAL_IN(ADSR, "VCA control input, exponential"),

    /// Mixer input 1.
    MIXER_IN_1(VCF, "Mixer input 1"),

    /// Mixer input 2.
    MIXER_IN_2(VCA, "Mixer input 2"),

    /// Left input.
    LEFT_IN(null, "Left input"),

    /// Right input.
    RIGHT_IN(null, "Right input"),

    /// Reverberator input.
    REVERB_IN(MIXER, "Reverberator input"),

    /// Voltage processor input 1.
    PROCESSOR_IN_1(null, "Voltage processor input 1"),

    /// Voltage processor input 2.
    PROCESSOR_IN_2(TEN_VOLTS, "Voltage processor input 2"),

    /// Voltage processor input 3.
    PROCESSOR_IN_3(null, "Voltage processor input 3"),

    /// Voltage processor input 4.
    PROCESSOR_IN_4(KEYBOARD_CV, "Voltage processor input 4"),

    /// Voltage processor input 5.
    PROCESSOR_IN_5(null, "Voltage processor input 5"),

    /// Voltage processor input 6.
    PROCESSOR_IN_6(TEN_VOLTS, "Voltage processor input 6"),

    /// Voltage processor input 7.
    PROCESSOR_IN_7(FOLLOWER, "Voltage processor input 7"),

    /// Sample and hold input.
    HOLD_IN(NOISE, "Sample and hold input"),

    /// External clock input.
    CLOCK_IN(CLOCK, "External clock input"),

    /// Electronic switch A.
    SWITCH_IN_A(null, "Electronic switch A"),

    /// Electronic switch B.
    SWITCH_IN_B(null, "Electronic switch B"),

    /// Multiple input.
    MULTIPLE_IN(null, "Multiple input");

    private final boolean input;
    private final Jack source;
    private final String label;

    /// Creates an output.
    Jack(final String label) {
        this.input = false;
        this.source = null;
        this.label = label;
    }

    /// Creates an input.
    Jack(final Jack source, final String label) {
        this.input = true;
        this.source = source;
        this.label = label;
    }

    /// {@return whether this is an input}
    public boolean isInput() {
        return this.input;
    }

    /// {@return the output an input is wired to while no cable is plugged in; empty for an output}
    public Optional<Jack> source() {
        return Optional.ofNullable(this.source);
    }

    /// {@return the name, in English like the print on the panel}
    public String label() {
        return this.label;
    }
}
