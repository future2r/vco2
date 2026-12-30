package name.ulbricht.vco2.dsp;

/// An envelope with attack, decay, sustain and release, whose curves are those of a capacitor. Without decay (sustain
/// level 1) it is an attack/release envelope.
public final class Envelope {

    /// The level the attack aims at. It is above 1, so that the attack reaches 1 at all.
    private static final double ATTACK_TARGET = 1.3;

    /// How many time constants the attack lasts until it reaches 1.
    private static final double ATTACK_CONSTANTS = Math.log(ATTACK_TARGET / (ATTACK_TARGET - 1));

    /// How many time constants decay and release last until only 1 percent is left.
    private static final double FALL_CONSTANTS = Math.log(100);

    private final double sampleRate;

    private double attack;
    private double decay;
    private double release;
    private double sustain = 1;

    private double level;
    private boolean gate;
    private boolean rising;

    /// Creates an envelope with the shortest times.
    ///
    /// @param sampleRate the samples per second
    public Envelope(final double sampleRate) {
        this.sampleRate = sampleRate;
        setTimes(0, 0, 0);
    }

    /// Sets the times.
    ///
    /// @param attackTime  how many seconds the envelope takes from 0 to 1
    /// @param decayTime   how many seconds it takes to nearly reach the sustain level
    /// @param releaseTime how many seconds it takes to nearly reach 0
    public void setTimes(final double attackTime, final double decayTime, final double releaseTime) {
        this.attack = toFactor(attackTime / ATTACK_CONSTANTS);
        this.decay = toFactor(decayTime / FALL_CONSTANTS);
        this.release = toFactor(releaseTime / FALL_CONSTANTS);
    }

    /// Sets the level that is held while the gate is open.
    ///
    /// @param sustainLevel the level from 0 to 1
    public void setSustain(final double sustainLevel) {
        this.sustain = sustainLevel;
    }

    private double toFactor(final double constant) {
        return 1 - Math.exp(-1 / Math.max(constant * this.sampleRate, 1));
    }

    /// Falls to 0 at once. If the gate is open, the attack starts again.
    public void reset() {
        this.level = 0;
        this.gate = false;
        this.rising = false;
    }

    /// Computes the next level.
    ///
    /// @param open    whether the gate is open
    /// @param trigger whether the attack starts again although the gate is open
    /// @return the level from 0 to 1
    public double next(final boolean open, final boolean trigger) {
        if (open && (trigger || !this.gate)) {
            this.rising = true;
        }
        this.gate = open;

        if (!open) {
            this.rising = false;
            this.level = Silence.settle(this.level - this.level * this.release, 0);
        } else if (this.rising) {
            this.level += (ATTACK_TARGET - this.level) * this.attack;
            if (this.level >= 1) {
                this.level = 1;
                this.rising = false;
            }
        } else {
            this.level = Silence.settle(this.level + (this.sustain - this.level) * this.decay, this.sustain);
        }
        return this.level;
    }
}
