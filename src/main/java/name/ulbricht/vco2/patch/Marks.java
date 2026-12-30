package name.ulbricht.vco2.patch;

import java.util.Set;

/// Controls and jacks to mark, because a text is about them.
///
/// @param device   the number of the device they belong to, from 0; it only matters in a piece
/// @param controls the controls
/// @param jacks    the jacks
public record Marks(int device, Set<Control> controls, Set<Jack> jacks) {

    /// Marks nothing.
    public static final Marks NONE = new Marks(Set.of(), Set.of());

    /// Creates an unchangeable selection.
    ///
    /// @param device   the number of the device
    /// @param controls the controls
    /// @param jacks    the jacks
    public Marks {
        controls = Set.copyOf(controls);
        jacks = Set.copyOf(jacks);
    }

    /// Creates a selection for a single device.
    ///
    /// @param controls the controls
    /// @param jacks    the jacks
    public Marks(final Set<Control> controls, final Set<Jack> jacks) {
        this(0, controls, jacks);
    }
}
