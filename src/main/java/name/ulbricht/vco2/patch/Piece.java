package name.ulbricht.vco2.patch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/// Four devices that play together, and what they share, unchangeable.
///
/// @param devices the devices, always [#DEVICES]
/// @param common  the positions of the controls all devices share
public record Piece(List<Device> devices, Map<Control, Double> common) implements Contents {

    /// The number of devices.
    public static final int DEVICES = 4;

    /// Creates a piece.
    ///
    /// @param devices the first devices; missing ones are switched off
    /// @param common  the shared positions; a missing control gets its initial position
    /// @throws IllegalArgumentException if there are too many devices or a position is impossible
    public Piece {
        if (devices.size() > DEVICES) {
            throw new IllegalArgumentException("Too many devices: " + devices.size());
        }
        final var all = new ArrayList<>(devices);
        while (all.size() < DEVICES) {
            all.add(Device.OFF);
        }
        devices = List.copyOf(all);
        common = Patch.complete(common, true);
    }

    /// Creates a piece in which only the first device plays.
    ///
    /// @param patch the positions and cables of that device
    /// @return the piece
    public static Piece of(final Patch patch) {
        return new Piece(List.of(new Device("", patch)), Map.of());
    }

    /// Returns a device.
    ///
    /// @param number the number from 0
    /// @return the device
    public Device device(final int number) {
        return this.devices.get(number);
    }

    /// Returns the position of a control.
    ///
    /// @param number  the number of the device from 0; does not matter for a shared control
    /// @param control the control
    /// @return the position from 0 to 1
    public double get(final int number, final Control control) {
        return control.isCommon() ? this.common.get(control) : device(number).patch().get(control);
    }

    /// Returns a piece with another device.
    ///
    /// @param number the number from 0
    /// @param device the device
    /// @return the new piece
    public Piece with(final int number, final Device device) {
        final var changed = new ArrayList<>(this.devices);
        changed.set(number, device);
        return new Piece(changed, this.common);
    }

    /// Returns a piece in which one control is moved.
    ///
    /// @param number   the number of the device from 0; does not matter for a shared control
    /// @param control  the control
    /// @param position the new position from 0 to 1
    /// @return the new piece
    public Piece with(final int number, final Control control, final double position) {
        if (control.isCommon()) {
            final var changed = Patch.copy(this.common);
            changed.put(control, position);
            return new Piece(this.devices, changed);
        }
        return with(number, device(number).withPatch(device(number).patch().with(control, position)));
    }

    /// Returns a piece in which one control of the first device or a shared one is moved.
    ///
    /// @param control  the control
    /// @param position the new position from 0 to 1
    /// @return the new piece
    public Piece with(final Control control, final double position) {
        return with(0, control, position);
    }
}
