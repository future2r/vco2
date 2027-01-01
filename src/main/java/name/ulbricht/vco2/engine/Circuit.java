package name.ulbricht.vco2.engine;

import java.util.Map;

import name.ulbricht.vco2.dsp.Clock;
import name.ulbricht.vco2.dsp.DcBlocker;
import name.ulbricht.vco2.dsp.Envelope;
import name.ulbricht.vco2.dsp.EnvelopeFollower;
import name.ulbricht.vco2.dsp.LadderFilter;
import name.ulbricht.vco2.dsp.Lag;
import name.ulbricht.vco2.dsp.Noise;
import name.ulbricht.vco2.dsp.Oscillator;
import name.ulbricht.vco2.dsp.PowerOfTwo;
import name.ulbricht.vco2.dsp.SampleAndHold;
import name.ulbricht.vco2.dsp.Saturation;
import name.ulbricht.vco2.dsp.SpringReverb;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Scale;

/// The modules behind the front panel and the wires between them. Used by the render thread only.
///
/// All signals are voltages: audio signals reach 5 volts, envelopes 10 volts, and one volt more raises a frequency by
/// an octave. No output exceeds 10 volts, so that a loop of cables cannot grow beyond all limits.
///
/// Every module writes its outputs, and every input reads the output it is connected to. Where a cable leads back to a
/// module that has already been computed, the signal arrives one sample later.
final class Circuit {

    /// The peak of an audio signal.
    private static final double AUDIO = 5;

    /// The voltage of a fully open envelope, and the highest one the modules can give.
    private static final double FULL = 10;

    /// The voltage from which on a gate is open.
    private static final double GATE = 1;

    /// How much lower the low frequency range of an oscillator is, in octaves: 0.03 instead of 10 Hertz.
    private static final double LOW_RANGE = Math.log(0.03 / 10) / Math.log(2);

    private static final double LOWEST_FREQUENCY = Math.log(Scale.FREQUENCY.toValue(0)) / Math.log(2);
    private static final double FREQUENCY_RANGE = Math.log(Scale.FREQUENCY.toValue(1)) / Math.log(2)
            - LOWEST_FREQUENCY;

    /// The gain at the exponential input of the VCA doubles with every volt; this scales it to 1 at 10 volts.
    private static final double CURVE_SCALE = 1 / (Math.pow(2, FULL) - 1);

    /// The seed of the noise of the first device. It is fixed, so that the same patch always sounds the same.
    private static final long SEED = 2600;

    private Wiring wiring = new Wiring(Map.of());
    private final double[] volts = new double[Jack.values().length];
    private final Controls controls;

    // what the controls mean that only take effect with the next block
    private double portamentoTime;
    private double lagTime;
    private double clockRate;
    private double preampGain;

    /// The position of the pan control and how loud each side is at it.
    private double pan = Double.NaN;
    private double leftGain;
    private double rightGain;

    private final PowerOfTwo power1 = new PowerOfTwo();
    private final PowerOfTwo power2 = new PowerOfTwo();
    private final PowerOfTwo power3 = new PowerOfTwo();
    private final PowerOfTwo cornerPower = new PowerOfTwo();
    private final PowerOfTwo gainPower = new PowerOfTwo();
    private final Lag portamento;
    private final Lag lag;
    private final Clock clock;
    private final SampleAndHold hold = new SampleAndHold();
    private final Envelope adsr;
    private final Envelope ar;
    private final Noise noise;
    private final Oscillator vco1;
    private final Oscillator vco2;
    private final Oscillator vco3;
    private final DcBlocker ringBlocker1;
    private final DcBlocker ringBlocker2;
    private final LadderFilter vcf;
    private final DcBlocker vcaBlocker;
    private final DcBlocker mixerBlocker;
    private final EnvelopeFollower follower;
    private final SpringReverb reverb;

    /// Creates the circuit with all controls at 0 and without cables.
    ///
    /// @param sampleRate the samples per second
    /// @param number     the number of the device from 0, which has a noise of its own
    Circuit(final double sampleRate, final int number) {
        this.controls = new Controls(sampleRate, Control.values()[0], Control.KEYBOARD_PORTAMENTO);
        this.portamento = new Lag(sampleRate);
        this.lag = new Lag(sampleRate);
        this.clock = new Clock(sampleRate);
        this.adsr = new Envelope(sampleRate);
        this.ar = new Envelope(sampleRate);
        this.noise = new Noise(sampleRate, SEED + number);
        this.vco1 = new Oscillator(sampleRate);
        this.vco2 = new Oscillator(sampleRate);
        this.vco3 = new Oscillator(sampleRate);
        this.ringBlocker1 = new DcBlocker(sampleRate);
        this.ringBlocker2 = new DcBlocker(sampleRate);
        this.vcf = new LadderFilter(sampleRate);
        this.vcaBlocker = new DcBlocker(sampleRate);
        this.mixerBlocker = new DcBlocker(sampleRate);
        this.follower = new EnvelopeFollower(sampleRate);
        this.reverb = new SpringReverb(sampleRate);
    }

    /// Connects the inputs.
    ///
    /// @param newWiring the connections
    void connect(final Wiring newWiring) {
        this.wiring = newWiring;
    }

    /// Forgets what was played before.
    void silence() {
        this.adsr.reset();
        this.ar.reset();
        this.mixerBlocker.reset();
        this.reverb.clear();
    }

    /// Moves the controls.
    ///
    /// @param positions the positions of all controls
    void move(final Positions positions) {
        this.controls.move(positions);
    }

    /// Prepares what does not have to follow the controls sample by sample.
    void beginBlock() {
        this.adsr.setTimes(value(Control.ADSR_ATTACK), value(Control.ADSR_DECAY), value(Control.ADSR_RELEASE));
        this.adsr.setSustain(at(Control.ADSR_SUSTAIN));
        this.ar.setTimes(value(Control.AR_ATTACK), 0, value(Control.AR_RELEASE));
        this.portamentoTime = value(Control.KEYBOARD_PORTAMENTO);
        this.lagTime = value(Control.PROCESSOR_LAG);
        this.clockRate = value(Control.HOLD_RATE);
        this.preampGain = Math.pow(10, 1 + Math.rint(value(Control.PREAMP_RANGE)));
    }

    /// Computes the next sample of all modules.
    ///
    /// @param keyboardVolts the voltage of the key, one volt per octave
    /// @param gate          whether a key is held
    /// @param trigger       whether a key has just been pressed
    /// @param start         whether the button for a manual start is held
    void next(final double keyboardVolts, final boolean gate, final boolean trigger, final boolean start) {
        this.controls.follow();
        this.volts[Jack.TEN_VOLTS.ordinal()] = FULL;
        nextKeyboard(keyboardVolts, gate, trigger);
        nextClock();
        nextEnvelopes(trigger, start);
        nextOscillators();
        nextFilterAndAmplifier();
        nextMixer();
        nextProcessors();
    }

    private void nextKeyboard(final double keyboardVolts, final boolean gate, final boolean trigger) {
        final var interval = isOn(Control.KEYBOARD_FIXED) ? 1 : Scale.INTERVAL.toValue(at(Control.KEYBOARD_INTERVAL));
        final var tuned = keyboardVolts * interval + Scale.FINE_TUNE.toValue(at(Control.KEYBOARD_TUNING));
        put(Jack.KEYBOARD_CV, this.portamento.next(tuned, this.portamentoTime));
        put(Jack.GATE, gate ? FULL : 0);
        put(Jack.TRIGGER, trigger ? FULL : 0);
    }

    private void nextClock() {
        put(Jack.CLOCK, this.clock.next(this.clockRate) ? FULL : 0);
        final var high = in(Jack.CLOCK_IN) > GATE;
        put(Jack.HOLD, this.hold.next(in(Jack.HOLD_IN) * at(Control.HOLD_LEVEL), high));
        put(Jack.SWITCH, high ? in(Jack.SWITCH_IN_A) : in(Jack.SWITCH_IN_B));
    }

    private void nextEnvelopes(final boolean trigger, final boolean start) {
        final var keyboard = isOn(Control.GATE_KEYBOARD);
        final var open = start || (keyboard ? this.volts[Jack.GATE.ordinal()] : in(Jack.GATE_IN)) > GATE;
        put(Jack.ADSR, FULL * this.adsr.next(open, keyboard && trigger));
        put(Jack.AR, FULL * this.ar.next(open, false));
    }

    private void nextOscillators() {
        put(Jack.NOISE, AUDIO * at(Control.NOISE_LEVEL) * this.noise.next(at(Control.NOISE_COLOR)));

        this.vco1.next(frequency(this.power1, Control.VCO1_FREQUENCY, Control.VCO1_FINE,
                isOn(Control.VCO1_LOW), Jack.VCO1_KEYBOARD_IN, in(Jack.VCO1_FM_IN_1) * at(Control.VCO1_FM_HOLD)
                        + in(Jack.VCO1_FM_IN_2) * at(Control.VCO1_FM_ADSR)
                        + in(Jack.VCO1_FM_IN_3) * at(Control.VCO1_FM_VCO2)), 0.5);
        put(Jack.VCO1_SAWTOOTH, AUDIO * this.vco1.sawtooth());
        put(Jack.VCO1_SQUARE, AUDIO * this.vco1.square());

        final var width2 = Scale.PULSE_WIDTH.toValue(at(Control.VCO2_WIDTH))
                + in(Jack.VCO2_PWM_IN) * at(Control.VCO2_PWM) / FULL;
        this.vco2.next(frequency(this.power2, Control.VCO2_FREQUENCY, Control.VCO2_FINE,
                isOn(Control.VCO2_LOW), Jack.VCO2_KEYBOARD_IN, in(Jack.VCO2_FM_IN_1) * at(Control.VCO2_FM_HOLD)
                        + in(Jack.VCO2_FM_IN_2) * at(Control.VCO2_FM_ADSR)
                        + in(Jack.VCO2_FM_IN_3) * at(Control.VCO2_FM_VCO1)), Saturation.clip(width2, 0.05, 0.95));
        put(Jack.VCO2_TRIANGLE, AUDIO * this.vco2.triangle());
        put(Jack.VCO2_SAWTOOTH, AUDIO * this.vco2.sawtooth());
        put(Jack.VCO2_SINE, AUDIO * this.vco2.sine());
        put(Jack.VCO2_PULSE, AUDIO * this.vco2.pulse());

        this.vco3.next(frequency(this.power3, Control.VCO3_FREQUENCY, Control.VCO3_FINE,
                isOn(Control.VCO3_LOW), Jack.VCO3_KEYBOARD_IN, in(Jack.VCO3_FM_IN_1) * at(Control.VCO3_FM_NOISE)
                        + in(Jack.VCO3_FM_IN_2) * at(Control.VCO3_FM_ADSR)
                        + in(Jack.VCO3_FM_IN_3) * at(Control.VCO3_FM_VCO2)),
                Scale.PULSE_WIDTH.toValue(at(Control.VCO3_WIDTH)));
        put(Jack.VCO3_SAWTOOTH, AUDIO * this.vco3.sawtooth());
        put(Jack.VCO3_PULSE, AUDIO * this.vco3.pulse());

        final var direct = isOn(Control.RING_DC);
        final var ring1 = in(Jack.RING_IN_1) * at(Control.RING_VCO1);
        final var ring2 = in(Jack.RING_IN_2) * at(Control.RING_VCO2);
        final var coupled1 = this.ringBlocker1.next(ring1);
        final var coupled2 = this.ringBlocker2.next(ring2);
        put(Jack.RING, (direct ? ring1 * ring2 : coupled1 * coupled2) / AUDIO);
    }

    /// Computes the frequency of an oscillator. In the low range, the wire from the keyboard is interrupted; a cable
    /// still works.
    private double frequency(final PowerOfTwo power, final Control coarse, final Control fine, final boolean low,
            final Jack keyboard, final double modulation) {
        final var connected = !low || this.wiring.hasCable(keyboard);
        return hertz(power, coarse, fine, (low ? LOW_RANGE : 0) + (connected ? in(keyboard) : 0) + modulation);
    }

    private double hertz(final PowerOfTwo power, final Control coarse, final Control fine,
            final double octaves) {
        final var sum = LOWEST_FREQUENCY + FREQUENCY_RANGE * at(coarse) + Scale.FINE_TUNE.toValue(at(fine)) + octaves;
        return power.of(Saturation.clip(sum, -20, 20));
    }

    private void nextFilterAndAmplifier() {
        final var filtered = in(Jack.VCF_IN_1) * at(Control.VCF_RING) + in(Jack.VCF_IN_2) * at(Control.VCF_VCO1)
                + in(Jack.VCF_IN_3) * at(Control.VCF_VCO2) + in(Jack.VCF_IN_4) * at(Control.VCF_VCO3)
                + in(Jack.VCF_IN_5) * at(Control.VCF_NOISE);
        final var corner = hertz(this.cornerPower, Control.VCF_FREQUENCY, Control.VCF_FINE,
                in(Jack.VCF_KEYBOARD_IN) + in(Jack.VCF_FM_IN_1) * at(Control.VCF_FM_ADSR)
                        + in(Jack.VCF_FM_IN_2) * at(Control.VCF_FM_VCO2));
        put(Jack.VCF, FULL * this.vcf.next(filtered / FULL, corner, at(Control.VCF_RESONANCE)));

        final var amplified = this.vcaBlocker.next(in(Jack.VCA_IN_1) * at(Control.VCA_VCF)
                + in(Jack.VCA_IN_2) * at(Control.VCA_RING));
        final var linear = in(Jack.VCA_LINEAR_IN) * at(Control.VCA_AR) / FULL;
        final var gain = at(Control.VCA_GAIN) + linear
                + curve(in(Jack.VCA_EXPONENTIAL_IN) * at(Control.VCA_ADSR));
        put(Jack.VCA, FULL * Saturation.limit(amplified * Saturation.clip(gain, 0, 2) / FULL));
    }

    /// Returns the gain at the exponential input: 0 at 0 volts, 1 at 10 volts.
    private double curve(final double control) {
        return control <= 0 ? 0 : (this.gainPower.of(control) - 1) * CURVE_SCALE;
    }

    private void nextMixer() {
        final var channel1 = in(Jack.MIXER_IN_1) * at(Control.MIXER_VCF);
        final var channel2 = in(Jack.MIXER_IN_2) * at(Control.MIXER_VCA);
        final var mixed = this.mixerBlocker.next(channel1 + channel2);
        put(Jack.MIXER_CHANNEL_1, channel1);
        put(Jack.MIXER_CHANNEL_2, channel2);
        put(Jack.MIXER, mixed);
        final var echo = AUDIO * this.reverb.next(in(Jack.REVERB_IN) / AUDIO);
        put(Jack.REVERB, echo);

        // equally loud at every position; in the middle, each side gets the whole signal
        final var position = at(Control.MIXER_PAN);
        if (position != this.pan) {
            this.pan = position;
            this.leftGain = Math.sqrt(2) * Math.cos(position * Math.PI / 2);
            this.rightGain = Math.sqrt(2) * Math.sin(position * Math.PI / 2);
        }
        put(Jack.LEFT, mixed * this.leftGain + in(Jack.LEFT_IN) + echo * at(Control.REVERB_LEFT));
        put(Jack.RIGHT, mixed * this.rightGain + in(Jack.RIGHT_IN) + echo * at(Control.REVERB_RIGHT));
    }

    private void nextProcessors() {
        final var preamp = in(Jack.PREAMP_IN) * at(Control.PREAMP_GAIN) * this.preampGain;
        put(Jack.PREAMP, FULL * Saturation.limit(preamp / FULL));
        put(Jack.FOLLOWER, this.follower.next(in(Jack.FOLLOWER_IN) * at(Control.FOLLOWER_LEVEL)));
        put(Jack.INVERTER_1, -(in(Jack.PROCESSOR_IN_1) + in(Jack.PROCESSOR_IN_2) * at(Control.PROCESSOR_1)
                + in(Jack.PROCESSOR_IN_3) + in(Jack.PROCESSOR_IN_4) * at(Control.PROCESSOR_2)));
        put(Jack.INVERTER_2, -(in(Jack.PROCESSOR_IN_5) + in(Jack.PROCESSOR_IN_6) * at(Control.PROCESSOR_3)));
        put(Jack.LAG, this.lag.next(in(Jack.PROCESSOR_IN_7), this.lagTime));
        final var multiple = in(Jack.MULTIPLE_IN);
        put(Jack.MULTIPLE_1, multiple);
        put(Jack.MULTIPLE_2, multiple);
        put(Jack.MULTIPLE_3, multiple);
    }

    /// Returns the voltage at a jack.
    ///
    /// @param jack an output
    /// @return the voltage
    double volts(final Jack jack) {
        return this.volts[jack.ordinal()];
    }

    /// Returns where a control is on its way to its target.
    ///
    /// @param control the control
    /// @return the position from 0 to 1
    double position(final Control control) {
        return at(control);
    }

    private void put(final Jack output, final double voltage) {
        this.volts[output.ordinal()] = Saturation.clip(voltage, -FULL, FULL);
    }

    private double in(final Jack input) {
        final var source = this.wiring.source(input);
        return source < 0 ? 0 : this.volts[source];
    }

    private double at(final Control control) {
        return this.controls.at(control);
    }

    private double value(final Control control) {
        return this.controls.value(control);
    }

    private boolean isOn(final Control control) {
        return this.controls.isOn(control);
    }
}
