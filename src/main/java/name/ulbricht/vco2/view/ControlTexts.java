package name.ulbricht.vco2.view;

import java.util.List;
import java.util.function.ToDoubleFunction;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Scale;

/// Describes the positions of the controls.
final class ControlTexts {

    /// How much lower the low range of the oscillators is.
    private static final double LOW_RANGE = 0.03 / 10;

    private static final List<String> NOTES = List.of("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B");

    private ControlTexts() {
    }

    /// Describes the position of a control.
    ///
    /// @param control   the control
    /// @param positions gives the position of every control
    /// @return the name and the value, for example "VCO 1 initial frequency: 440 Hz"
    static String describe(final Control control, final ToDoubleFunction<Control> positions) {
        return Messages.format("control.description", control.label(), value(control, positions));
    }

    private static String value(final Control control, final ToDoubleFunction<Control> positions) {
        final var position = positions.applyAsDouble(control);
        return control.scale() == Scale.FREQUENCY
                ? frequency(control.scale().toValue(position) * (isLow(control, positions) ? LOW_RANGE : 1))
                : value(control, position);
    }

    /// Describes the position of a control that does not depend on other ones.
    ///
    /// @param control  the control
    /// @param position the position from 0 to 1
    /// @return the value with its unit
    static String value(final Control control, final double position) {
        final var value = control.scale().toValue(position);
        return switch (control.scale()) {
            case LEVEL, PULSE_WIDTH -> percent(value);
            case SWITCH -> Messages.format(switchKey(control) + (position > 0.5 ? ".on" : ".off"));
            case THREE_WAY_SWITCH -> Messages.format("control.factor", Math.pow(10, 1 + Math.rint(value)));
            case FREQUENCY, CLOCK_RATE, PHASER_RATE -> frequency(value);
            case FINE_TUNE -> Messages.format("control.cents", Math.rint(value * 1200));
            case ATTACK_TIME, FALL_TIME, LAG_TIME, ECHO_TIME -> value < 1
                    ? Messages.format("control.milliseconds", rounded(value * 1000))
                    : Messages.format("control.seconds", rounded(value));
            case PAN -> Math.abs(value) < 0.005 ? Messages.format("control.center")
                    : Messages.format(value < 0 ? "control.left" : "control.right", percent(Math.abs(value)));
            case STEP -> NOTES.get((int) Math.rint(value) % NOTES.size()) + (2 + (int) Math.rint(value) / NOTES.size());
            case TEMPO -> Messages.format("control.beatsPerMinute", Math.rint(value));
            case INTERVAL -> Messages.format("control.voltsPerOctave", rounded(value));
        };
    }

    /// The switches on the panel choose between two connections, the ones below it switch something on.
    private static String switchKey(final Control control) {
        return control.compareTo(Control.STRINGS_ON) < 0 || control == Control.DEVICE_SEQUENCED
                ? "control." + control : "control.switch";
    }

    private static boolean isLow(final Control control, final ToDoubleFunction<Control> positions) {
        return switch (control) {
            case VCO1_FREQUENCY -> positions.applyAsDouble(Control.VCO1_LOW) > 0.5;
            case VCO2_FREQUENCY -> positions.applyAsDouble(Control.VCO2_LOW) > 0.5;
            case VCO3_FREQUENCY -> positions.applyAsDouble(Control.VCO3_LOW) > 0.5;
            default -> false;
        };
    }

    private static String percent(final double value) {
        return Messages.format("control.percent", value);
    }

    /// Describes a frequency.
    ///
    /// @param hertz the frequency in Hertz
    /// @return the value with its unit
    static String frequency(final double hertz) {
        return hertz < 1000 ? Messages.format("control.hertz", rounded(hertz))
                : Messages.format("control.kilohertz", rounded(hertz / 1000));
    }

    /// Rounds to three significant digits.
    private static double rounded(final double value) {
        final var unit = Math.pow(10, Math.floor(Math.log10(Math.max(value, 0.001))) - 2);
        return Math.rint(value / unit) * unit;
    }
}
