package name.ulbricht.vco2.engine;

import name.ulbricht.vco2.dsp.Signal;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

/// Plays an engine into the memory instead of the audio output, as fast as it can.
public final class Player {

    private final Engine engine = new Engine();
    private final float[] left = new float[Engine.BLOCK];
    private final float[] right = new float[Engine.BLOCK];

    /// Creates a player.
    public Player(final Piece piece) {
        this.engine.load(piece);
        // the controls take some milliseconds to get to their positions
        play(0.1);
    }

    /// Creates a player of one device.
    public Player(final Patch patch) {
        this(Piece.of(patch));
    }

    /// Starts a piece with its held chords.
    public static Player start(final Piece piece) {
        final var player = new Player(piece);
        for (var number = 0; number < Piece.DEVICES; number++) {
            for (final var key : piece.device(number).held()) {
                player.engine.press(number, key);
            }
        }
        player.engine.setRunning(true);
        return player;
    }

    /// Returns the engine.
    public Engine engine() {
        return this.engine;
    }

    /// Plays both channels.
    public Stereo playStereo(final double seconds) {
        final var blocks = (int) Math.ceil(seconds * Engine.SAMPLE_RATE / Engine.BLOCK);
        final var leftSamples = new double[blocks * Engine.BLOCK];
        final var rightSamples = new double[blocks * Engine.BLOCK];
        for (var block = 0; block < blocks; block++) {
            this.engine.render(this.left, this.right);
            for (var index = 0; index < Engine.BLOCK; index++) {
                leftSamples[block * Engine.BLOCK + index] = this.left[index];
                rightSamples[block * Engine.BLOCK + index] = this.right[index];
            }
        }
        return new Stereo(new Signal(Engine.SAMPLE_RATE, leftSamples), new Signal(Engine.SAMPLE_RATE, rightSamples));
    }

    /// Plays and returns the left channel.
    public Signal play(final double seconds) {
        return playStereo(seconds).left();
    }

    /// Both channels.
    public record Stereo(Signal left, Signal right) {
    }
}
