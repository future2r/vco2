package name.ulbricht.vco2.patch;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/// All positions of one device, unchangeable.
///
/// @param positions the position of every control that belongs to a device, from 0 to 1
/// @param cables    the plugged cables: which output each input gets
public record Patch(Map<Control, Double> positions, Map<Jack, Jack> cables) implements Contents {

    /// The patch with every control at its initial position and without cables.
    public static final Patch INITIAL = new Patch(Map.of(), Map.of());

    /// Creates a patch.
    ///
    /// @param positions the positions; a missing control gets its initial position
    /// @param cables    the cables, from input to output
    /// @throws IllegalArgumentException if a position is not between 0 and 1, a control is shared by all devices, or a
    ///                                  cable does not lead from an output to an input
    public Patch {
        final var allCables = new EnumMap<Jack, Jack>(Jack.class);
        cables.forEach((input, output) -> {
            if (!canConnect(output, input)) {
                throw new IllegalArgumentException("No cable can lead from " + output + " to " + input);
            }
            allCables.put(input, output);
        });
        positions = complete(positions, false);
        cables = Collections.unmodifiableMap(allCables);
    }

    /// Checks positions and adds the missing ones.
    ///
    /// @param positions the known positions
    /// @param common    whether they are those of the shared controls, or else those of a device
    /// @return the unchangeable positions of all these controls
    /// @throws IllegalArgumentException if a position is not between 0 and 1 or belongs to another control
    static Map<Control, Double> complete(final Map<Control, Double> positions, final boolean common) {
        final var all = new EnumMap<Control, Double>(Control.class);
        for (final var control : Control.values()) {
            if (control.isCommon() == common) {
                final double position = positions.getOrDefault(control, control.initial());
                // also refuses NaN
                if (!(position >= 0 && position <= 1)) {
                    throw new IllegalArgumentException(control + " cannot be at " + position);
                }
                all.put(control, position);
            } else if (positions.containsKey(control)) {
                throw new IllegalArgumentException(control + " does not belong here");
            }
        }
        return Collections.unmodifiableMap(all);
    }

    /// Copies positions, so that they can be changed.
    ///
    /// @param positions the positions
    /// @return the copy
    static Map<Control, Double> copy(final Map<Control, Double> positions) {
        final var copy = new EnumMap<Control, Double>(Control.class);
        copy.putAll(positions);
        return copy;
    }

    /// Returns whether a cable can lead from one jack to another one.
    ///
    /// @param output where the cable starts
    /// @param input  where it leads to
    /// @return whether they are an output on the panel and an input
    public static boolean canConnect(final Jack output, final Jack input) {
        return input.isInput() && !output.isInput() && output != Jack.TEN_VOLTS;
    }

    /// Returns the position of a control.
    ///
    /// @param control the control
    /// @return the position from 0 to 1
    public double get(final Control control) {
        return this.positions.get(control);
    }

    /// Returns a patch in which one control is moved.
    ///
    /// @param control  the control
    /// @param position the new position from 0 to 1
    /// @return the new patch
    public Patch with(final Control control, final double position) {
        final var changed = copy(this.positions);
        changed.put(control, position);
        return new Patch(changed, this.cables);
    }

    /// Returns a patch with the sound of this one at the place in the mix of another one, switched on.
    ///
    /// @param place the other patch
    /// @return the new patch
    public Patch at(final Patch place) {
        final var changed = copy(this.positions);
        for (final var control : List.of(Control.DEVICE_SEQUENCED, Control.DEVICE_LEVEL, Control.DEVICE_PAN)) {
            changed.put(control, place.get(control));
        }
        changed.put(Control.DEVICE_ON, 1.0);
        return new Patch(changed, this.cables);
    }

    /// Returns a patch with one more cable. It replaces the one that is plugged into the same input.
    ///
    /// @param output where the cable starts
    /// @param input  where it leads to
    /// @return the new patch
    public Patch withCable(final Jack output, final Jack input) {
        final var changed = new EnumMap<Jack, Jack>(Jack.class);
        changed.putAll(this.cables);
        changed.put(input, output);
        return new Patch(this.positions, changed);
    }

    /// Returns a patch in which one input has no cable.
    ///
    /// @param input the input
    /// @return the new patch
    public Patch withoutCable(final Jack input) {
        final var changed = new EnumMap<Jack, Jack>(Jack.class);
        changed.putAll(this.cables);
        changed.remove(input);
        return new Patch(this.positions, changed);
    }
}
