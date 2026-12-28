package name.ulbricht.vco2.engine;

import java.util.Map;

import name.ulbricht.vco2.patch.Jack;

/// Which output every input is connected to, prepared for the render thread. Never changed after it was created.
final class Wiring {

    private final int[] sources = new int[Jack.values().length];
    private final boolean[] cabled = new boolean[Jack.values().length];

    /// Finds the output for every input: that of the cable, or else that of the internal wire.
    ///
    /// @param cables the plugged cables, from input to output
    Wiring(final Map<Jack, Jack> cables) {
        for (final var jack : Jack.values()) {
            final var cable = cables.get(jack);
            this.cabled[jack.ordinal()] = cable != null;
            this.sources[jack.ordinal()] = cable != null ? cable.ordinal()
                    : jack.source().map(Jack::ordinal).orElse(-1);
        }
    }

    /// Returns the number of the output an input is connected to, or -1 if it gets nothing.
    int source(final Jack input) {
        return this.sources[input.ordinal()];
    }

    /// Returns whether a cable is plugged into an input.
    boolean hasCable(final Jack input) {
        return this.cabled[input.ordinal()];
    }
}
