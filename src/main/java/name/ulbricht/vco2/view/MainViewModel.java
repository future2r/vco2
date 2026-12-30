package name.ulbricht.vco2.view;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.ScopeBuffer;
import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Patch;

/// The state of the main window and its commands. It passes every change on to the engine and needs no running JavaFX.
public final class MainViewModel {

    private final Engine engine;
    private final Map<Control, DoubleProperty> positions = new EnumMap<>(Control.class);
    private final ReadOnlyObjectWrapper<Map<Jack, Jack>> cables =
            new ReadOnlyObjectWrapper<>(this, "cables", Map.of());
    private final ReadOnlyObjectWrapper<Optional<Jack>> chosenJack =
            new ReadOnlyObjectWrapper<>(this, "chosenJack", Optional.empty());
    private final ReadOnlyObjectWrapper<Patch> patch = new ReadOnlyObjectWrapper<>(this, "patch", Patch.INITIAL);
    private final ReadOnlyStringWrapper status = new ReadOnlyStringWrapper(this, "status", "");

    /// Whether a whole patch is being set, which does not describe every control.
    private boolean loading;

    private final SoundViewModel sounds;
    private final LessonViewModel lessons;
    private final ExplanationViewModel explanation;
    private final ReadOnlyObjectWrapper<Marks> marks = new ReadOnlyObjectWrapper<>(this, "marks", Marks.NONE);

    /// Creates the state of a new window with the first sound of the library.
    ///
    /// @param engine  plays the patch
    /// @param dialogs asks the user
    public MainViewModel(final Engine engine, final Dialogs dialogs) {
        this.engine = engine;
        for (final var control : Control.values()) {
            final var position = new SimpleDoubleProperty(this, control.name(), control.initial());
            this.positions.put(control, position);
            position.subscribe((_, value) -> move(control, value.doubleValue()));
        }
        this.sounds = new SoundViewModel(this, dialogs);
        this.lessons = new LessonViewModel(this.sounds);
        this.explanation = new ExplanationViewModel(this.sounds, this.lessons);
        this.lessons.stepProperty().subscribe(this::mark);
        this.explanation.pointProperty().subscribe(this::mark);
    }

    private void mark() {
        this.marks.set(this.lessons.stepProperty().get().map(LessonStep::marks)
                .or(() -> this.explanation.pointProperty().get().map(Point::marks)).orElse(Marks.NONE));
    }

    private void move(final Control control, final double position) {
        this.engine.move(control, position);
        if (!this.loading) {
            this.patch.set(this.patch.get().with(control, position));
            this.status.set(ControlTexts.describe(control, moved -> this.positions.get(moved).get()));
        }
    }

    /// Returns the position of a control.
    ///
    /// @param control the control
    /// @return the property, from 0 to 1
    public DoubleProperty positionProperty(final Control control) {
        return this.positions.get(control);
    }

    /// Returns the plugged cables.
    ///
    /// @return the property with an unchangeable map from input to output
    public ReadOnlyObjectProperty<Map<Jack, Jack>> cablesProperty() {
        return this.cables.getReadOnlyProperty();
    }

    /// Returns the jack where a cable starts whose other end is not yet plugged in.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Optional<Jack>> chosenJackProperty() {
        return this.chosenJack.getReadOnlyProperty();
    }

    /// Returns what the user has just done or can do next.
    ///
    /// @return the property, never `null`
    public ReadOnlyStringProperty statusProperty() {
        return this.status.getReadOnlyProperty();
    }

    /// {@return the samples played last}
    public ScopeBuffer scope() {
        return this.engine.scope();
    }

    /// {@return the positions of all controls and the cables}
    public Patch getPatch() {
        return this.patch.get();
    }

    /// Returns the positions of all controls and the cables.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Patch> patchProperty() {
        return this.patch.getReadOnlyProperty();
    }

    /// {@return the sounds of the library and the files}
    public SoundViewModel sounds() {
        return this.sounds;
    }

    /// {@return the introduction}
    public LessonViewModel lessons() {
        return this.lessons;
    }

    /// {@return the explanation of the loaded sound}
    public ExplanationViewModel explanation() {
        return this.explanation;
    }

    /// Returns what the introduction or the explanation is about at the moment.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Marks> marksProperty() {
        return this.marks.getReadOnlyProperty();
    }

    /// Sets all controls and cables.
    ///
    /// @param newPatch the patch
    public void setPatch(final Patch newPatch) {
        this.loading = true;
        try {
            newPatch.positions().forEach((control, position) -> this.positions.get(control).set(position));
        } finally {
            this.loading = false;
        }
        this.chosenJack.set(Optional.empty());
        setCables(newPatch);
    }

    private void setCables(final Patch newPatch) {
        this.engine.connect(newPatch.cables());
        this.cables.set(newPatch.cables());
        this.patch.set(newPatch);
        this.status.set(Messages.format("status.patching"));
    }

    /// Chooses a jack. The second jack completes a cable, if one is an output and the other one an input. An input that
    /// already has a cable loses it.
    ///
    /// @param jack the jack
    public void choose(final Jack jack) {
        final var first = this.chosenJack.get();
        if (first.filter(chosen -> chosen.isInput() != jack.isInput()).isPresent()) {
            plug(Optional.of(jack));
        } else if (first.filter(jack::equals).isPresent()) {
            plug(Optional.empty());
        } else if (this.cables.get().containsKey(jack)) {
            plug(Optional.empty());
            setCables(getPatch().withoutCable(jack));
        } else {
            start(jack);
        }
    }

    private void start(final Jack jack) {
        this.chosenJack.set(Optional.of(jack));
        this.status.set(Messages.format(jack.isInput() ? "status.chooseOutput" : "status.chooseInput", jack.label()));
    }

    /// Takes the end of a cable: the one that is plugged into the input, or that of a new cable.
    ///
    /// @param jack the jack
    public void pull(final Jack jack) {
        final var output = this.cables.get().get(jack);
        if (output != null) {
            setCables(getPatch().withoutCable(jack));
            start(output);
        } else {
            start(jack);
        }
    }

    /// Plugs in the loose end of the cable that starts at the chosen jack. The cable is dropped if it does not fit.
    ///
    /// @param jack the jack, or empty to drop the cable
    public void plug(final Optional<Jack> jack) {
        final var first = this.chosenJack.get();
        this.chosenJack.set(Optional.empty());
        this.status.set(Messages.format("status.patching"));
        if (first.isPresent() && jack.isPresent() && first.get().isInput() != jack.get().isInput()) {
            final var input = first.get().isInput() ? first.get() : jack.get();
            final var output = first.get().isInput() ? jack.get() : first.get();
            setCables(getPatch().withCable(output, input));
        }
    }

    /// Pulls out all cables.
    public void unplugAll() {
        plug(Optional.empty());
        setCables(new Patch(getPatch().positions(), Map.of()));
    }

    /// Starts the sequencer with its first step, or stops it.
    ///
    /// @param running whether it runs
    public void setSequencerRunning(final boolean running) {
        this.engine.setSequencerRunning(running);
    }

    /// {@return the step the sequencer plays, from 0, or -1 while it stands}
    public int sequencerStep() {
        return this.engine.step();
    }

    /// Sets all steps of the sequencer to the lowest key and lets none of them sound.
    public void clearSequence() {
        for (var step = 0; step < Engine.STEPS; step++) {
            positionProperty(Control.step(step)).set(0);
            positionProperty(Control.gate(step)).set(0);
        }
    }

    /// Presses a key.
    ///
    /// @param key the MIDI note number
    public void press(final int key) {
        this.engine.press(key);
    }

    /// Releases a key.
    ///
    /// @param key the MIDI note number
    public void release(final int key) {
        this.engine.release(key);
    }

    /// Releases all keys and the button for the manual start.
    public void releaseAll() {
        this.engine.releaseAll();
    }

    /// Starts the envelopes by hand, as long as the button is held.
    ///
    /// @param held whether it is held
    public void setManualStart(final boolean held) {
        this.engine.setManualStart(held);
    }
}
