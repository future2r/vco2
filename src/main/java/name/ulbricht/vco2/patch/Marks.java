package name.ulbricht.vco2.patch;

import java.util.Set;

/// Controls and jacks to mark, because a text is about them.
///
/// @param controls the controls
/// @param jacks    the jacks
public record Marks(Set<Control> controls, Set<Jack> jacks) {

    /// Marks nothing.
    public static final Marks NONE = new Marks(Set.of(), Set.of());

    /// Creates an unchangeable selection.
    ///
    /// @param controls the controls
    /// @param jacks    the jacks
    public Marks {
        controls = Set.copyOf(controls);
        jacks = Set.copyOf(jacks);
    }
}
