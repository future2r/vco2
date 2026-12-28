package name.ulbricht.vco2.engine;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import name.ulbricht.vco2.dsp.DrumKit;
import name.ulbricht.vco2.dsp.DrumKit.Drum;
import name.ulbricht.vco2.patch.Control;

/// The rhythms of one bar. A pattern has 16 steps or 12 for triplets; an "x" is a hit.
enum Rhythm {

    /// Triplets with a ringing cymbal.
    SWING(Control.RHYTHM_SWING, Map.of(
            Drum.CYMBAL, "x..x.xx..x.x",
            Drum.BASS_DRUM, "x.....x.....",
            Drum.HI_HAT, "...x.....x..")),

    /// Eighths with a strong second and fourth beat.
    ROCK(Control.RHYTHM_ROCK, Map.of(
            Drum.HI_HAT, "x.x.x.x.x.x.x.x.",
            Drum.BASS_DRUM, "x.......x.x.....",
            Drum.SNARE_DRUM, "....x.......x...")),

    /// Triplets with a strong second and fourth beat.
    SLOW_ROCK(Control.RHYTHM_SLOW_ROCK, Map.of(
            Drum.HI_HAT, "xxxxxxxxxxxx",
            Drum.BASS_DRUM, "x....xx.....",
            Drum.SNARE_DRUM, "...x.....x..")),

    /// Claves over congas.
    RHUMBA(Control.RHYTHM_RHUMBA, Map.of(
            Drum.CLAVES, "x..x...x..x.x...",
            Drum.MARACAS, "x.xxx.xxx.xxx.xx",
            Drum.CONGA, "....x.......x.xx",
            Drum.BASS_DRUM, "x.....x.x.....x.")),

    /// Claves over running sixteenths.
    BOSSA_NOVA(Control.RHYTHM_BOSSA_NOVA, Map.of(
            Drum.CLAVES, "x..x..x...x..x..",
            Drum.MARACAS, "xxxxxxxxxxxxxxxx",
            Drum.BASS_DRUM, "x..xx..xx..xx..x"));

    private static final List<Rhythm> ALL = List.of(values());
    private static final Drum[] DRUMS = Drum.values();

    private final Control control;

    /// For every instrument whether it is hit at a tick of the bar.
    private final boolean[][] hits = new boolean[Drum.values().length][Transport.BAR];

    Rhythm(final Control control, final Map<Drum, String> patterns) {
        this.control = control;
        new EnumMap<>(patterns).forEach((drum, pattern) -> {
            final var length = Transport.BAR / pattern.length();
            for (var step = 0; step < pattern.length(); step++) {
                this.hits[drum.ordinal()][step * length] = pattern.charAt(step) == 'x';
            }
        });
    }

    /// Hits the instruments of all rhythms that are switched on.
    ///
    /// @param tick     the tick of the bar
    /// @param controls tells which rhythms are on
    /// @param kit      the instruments
    static void play(final int tick, final Controls controls, final DrumKit kit) {
        // no iterators: the render thread must not allocate memory
        for (var drum = 0; drum < DRUMS.length; drum++) {
            for (var rhythm = 0; rhythm < ALL.size(); rhythm++) {
                final var current = ALL.get(rhythm);
                if (current.hits[drum][tick] && controls.isOn(current.control)) {
                    kit.hit(DRUMS[drum]);
                    break;
                }
            }
        }
    }
}
