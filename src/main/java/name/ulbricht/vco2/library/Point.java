package name.ulbricht.vco2.library;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.patch.Marks;

/// A part of the explanation of a sound: what some of its settings are good for.
///
/// @param sound the sound
/// @param index the position in the explanation, from 0
/// @param marks the controls and jacks it is about
public record Point(Sound sound, int index, Marks marks) {

    /// {@return the heading in the language of the user}
    public String title() {
        return text("title");
    }

    /// {@return the explanation in the language of the user}
    public String explanation() {
        return text("text");
    }

    private String text(final String kind) {
        return Messages.format("sound." + this.sound + "." + (this.index + 1) + "." + kind);
    }
}
