package name.ulbricht.vco2.view;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.IntStream;

import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;

import name.ulbricht.vco2.Messages;
import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.engine.ScopeBuffer;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.library.Point;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Device;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Marks;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Piece;

/// The state of the main window and its commands. It passes every change on to the engine and needs no running JavaFX.
///
/// One of the devices is the chosen one: the panel and the units below it show it, and the keys play it.
public final class MainViewModel {

    private final Engine engine;
    private final Map<Control, DoubleProperty> commonPositions = new EnumMap<>(Control.class);
    private final List<Map<Control, DoubleProperty>> devicePositions = new ArrayList<>();
    private final ReadOnlyObjectWrapper<Piece> piece =
            new ReadOnlyObjectWrapper<>(this, "piece", Piece.of(Patch.INITIAL));
    private final ReadOnlyIntegerWrapper device = new ReadOnlyIntegerWrapper(this, "device", 0);
    private final ReadOnlyObjectWrapper<Map<Jack, Jack>> cables =
            new ReadOnlyObjectWrapper<>(this, "cables", Map.of());
    private final ReadOnlyObjectWrapper<Optional<Jack>> chosenJack =
            new ReadOnlyObjectWrapper<>(this, "chosenJack", Optional.empty());
    private final BooleanProperty running = new SimpleBooleanProperty(this, "running");
    private final ReadOnlyStringWrapper status = new ReadOnlyStringWrapper(this, "status", "");

    /// Take over what the user is still typing.
    private final List<Runnable> inputs = new ArrayList<>();

    /// Whether a whole piece is being set, which does not describe every control.
    private boolean loading;

    private final KeysViewModel keys;
    private final SoundViewModel sounds;
    private final RecordingViewModel recording;
    private final LessonViewModel lessons;
    private final ExplanationViewModel explanation;
    private final ReadOnlyObjectWrapper<Marks> marks = new ReadOnlyObjectWrapper<>(this, "marks", Marks.NONE);

    /// Creates the state of a new window with the first sound of the library.
    ///
    /// @param engine  plays the piece
    /// @param dialogs asks the user
    public MainViewModel(final Engine engine, final Dialogs dialogs) {
        this.engine = engine;
        for (var number = 0; number < Piece.DEVICES; number++) {
            this.devicePositions.add(new EnumMap<>(Control.class));
        }
        for (final var control : Control.values()) {
            if (control.isCommon()) {
                this.commonPositions.put(control, position(0, control));
            } else {
                for (var number = 0; number < Piece.DEVICES; number++) {
                    this.devicePositions.get(number).put(control, position(number, control));
                }
            }
        }
        this.keys = new KeysViewModel(this, engine);
        this.sounds = new SoundViewModel(this, dialogs);
        this.recording = new RecordingViewModel(engine, dialogs, this.sounds);
        this.lessons = new LessonViewModel(this.sounds);
        this.explanation = new ExplanationViewModel(this, this.sounds, this.lessons);
        this.running.subscribe((_, isRunning) -> run(isRunning));
        this.lessons.stepProperty().subscribe(step -> {
            if (step.isPresent() && !step.get().places().contains(Place.START)) {
                // it would keep the keys from sounding
                this.running.set(false);
            }
            mark();
        });
        this.explanation.pointProperty().subscribe(this::mark);
        this.device.subscribe(this::mark);
    }

    private DoubleProperty position(final int number, final Control control) {
        final var position = new SimpleDoubleProperty(this, control.name(), control.initial());
        position.subscribe((_, value) -> move(number, control, value.doubleValue()));
        return position;
    }

    private void mark() {
        this.marks.set(this.lessons.stepProperty().get().map(step -> step.marks(getDevice()))
                .or(() -> this.explanation.pointProperty().get().filter(this.explanation::fits)
                        .map(Point::marks)).orElse(Marks.NONE));
    }

    private void move(final int number, final Control control, final double position) {
        this.engine.move(number, control, position);
        if (!this.loading) {
            this.piece.set(this.piece.get().with(number, control, position));
            this.status.set(ControlTexts.describe(control, moved -> positionProperty(number, moved).get()));
        }
    }

    /// Returns the position of a control of any device.
    ///
    /// @param number  the number of the device from 0; does not matter for a shared control
    /// @param control the control
    /// @return the property, from 0 to 1
    public DoubleProperty positionProperty(final int number, final Control control) {
        return control.isCommon() ? this.commonPositions.get(control) : this.devicePositions.get(number).get(control);
    }

    /// Returns the position of a shared control or one of the device that is chosen now.
    ///
    /// @param control the control
    /// @return the property, from 0 to 1
    public DoubleProperty positionProperty(final Control control) {
        return positionProperty(getDevice(), control);
    }

    /// Returns the number of the chosen device.
    ///
    /// @return the property, from 0
    public ReadOnlyIntegerProperty deviceProperty() {
        return this.device.getReadOnlyProperty();
    }

    /// {@return the number of the chosen device from 0}
    public int getDevice() {
        return this.device.get();
    }

    /// Chooses a device. Keys that are held at the one before are released.
    ///
    /// @param number the number from 0
    public void chooseDevice(final int number) {
        if (number != getDevice()) {
            this.keys.releaseAll();
            this.chosenJack.set(Optional.empty());
            this.device.set(number);
            this.cables.set(getPatch().cables());
            this.status.set(Messages.format("status.device", number + 1, this.piece.get().device(number).name()));
        }
    }

    /// Returns the plugged cables of the chosen device.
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

    /// {@return the positions of all controls and the cables of the chosen device}
    public Patch getPatch() {
        return this.piece.get().device(getDevice()).patch();
    }

    /// {@return everything that is set}
    public Piece getPiece() {
        return this.piece.get();
    }

    /// Returns everything that is set.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Piece> pieceProperty() {
        return this.piece.getReadOnlyProperty();
    }

    /// {@return the keys and the held chords}
    public KeysViewModel keys() {
        return this.keys;
    }

    /// {@return the sounds of the library and the files}
    public SoundViewModel sounds() {
        return this.sounds;
    }

    /// {@return the recording}
    public RecordingViewModel recording() {
        return this.recording;
    }

    /// {@return the introduction}
    public LessonViewModel lessons() {
        return this.lessons;
    }

    /// {@return the explanation of the loaded sound}
    public ExplanationViewModel explanation() {
        return this.explanation;
    }

    /// Ends the recording and asks whether to save, before the application ends.
    ///
    /// @return `true` if it may end
    public boolean confirmExit() {
        if (!this.sounds.confirmClose()) {
            return false;
        }
        this.recording.stop();
        return true;
    }

    /// Returns what the introduction or the explanation is about at the moment.
    ///
    /// @return the property, never `null`
    public ReadOnlyObjectProperty<Marks> marksProperty() {
        return this.marks.getReadOnlyProperty();
    }

    /// Sets everything.
    ///
    /// @param newPiece the piece
    public void setPiece(final Piece newPiece) {
        final var before = this.piece.get();
        this.loading = true;
        try {
            newPiece.common().forEach((control, position) -> positionProperty(control).set(position));
            for (var number = 0; number < Piece.DEVICES; number++) {
                final var positions = this.devicePositions.get(number);
                final var patch = newPiece.device(number).patch();
                patch.positions().forEach((control, position) -> positions.get(control).set(position));
                this.engine.connect(number, patch.cables());
            }
        } finally {
            this.loading = false;
        }
        this.chosenJack.set(Optional.empty());
        this.piece.set(newPiece);
        this.cables.set(getPatch().cables());
        this.keys.replaceChords(before);
        this.status.set(Messages.format("status.patching"));
    }

    /// Sets a device and leaves the others as they are.
    ///
    /// @param number    the number from 0
    /// @param newDevice the device
    public void setDevice(final int number, final Device newDevice) {
        setPiece(this.piece.get().with(number, newDevice));
    }

    /// Notes which chord a device holds. The engine plays it already.
    ///
    /// @param number the number of the device from 0
    /// @param chord  the keys
    void setHeld(final int number, final Set<Integer> chord) {
        final var current = this.piece.get();
        this.piece.set(current.with(number, current.device(number).withHeld(chord)));
    }

    /// Adds an input whose text is not yet in the piece while the user is typing.
    ///
    /// @param finish takes the text over, if there is one
    void addInput(final Runnable finish) {
        this.inputs.add(finish);
    }

    /// Takes over what the user is still typing, before the piece is saved or replaced.
    void finishInputs() {
        this.inputs.forEach(Runnable::run);
    }

    /// Changes the name of a device.
    ///
    /// @param number the number from 0
    /// @param name   the name; an empty one is ignored
    public void rename(final int number, final String name) {
        final var current = this.piece.get();
        final var renamed = current.device(number).withName(name);
        if (!renamed.name().isEmpty()) {
            this.piece.set(current.with(number, renamed));
        }
    }

    /// Sets all controls and cables of the chosen device.
    ///
    /// @param newPatch the patch
    public void setPatch(final Patch newPatch) {
        setDevice(getDevice(), this.piece.get().device(getDevice()).withPatch(newPatch));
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
            setPatch(getPatch().withoutCable(jack));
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
            setPatch(getPatch().withoutCable(jack));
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
            setPatch(getPatch().withCable(output, input));
        }
    }

    /// Pulls out all cables of the chosen device.
    public void unplugAll() {
        setPatch(new Patch(getPatch().positions(), Map.of()));
    }

    /// Returns whether the sequencers and the rhythm run. The view starts and stops them here.
    ///
    /// @return the property
    public BooleanProperty runningProperty() {
        return this.running;
    }

    private void run(final boolean isRunning) {
        if (isRunning) {
            wake();
        }
        this.engine.setRunning(isRunning);
        this.keys.playChords(isRunning);
    }

    /// Follows a sound that was loaded: while the sequencers run, it plays as if they were started after it.
    void playLoaded() {
        if (this.running.get()) {
            wake();
        }
    }

    /// Lets a sequencer play if nothing would be heard otherwise.
    private void wake() {
        if (isIdle()) {
            // this is no change the user has to save
            IntStream.concat(IntStream.of(getDevice()), IntStream.range(0, Piece.DEVICES))
                    .filter(number -> this.piece.get().device(number).isOn()).findFirst().ifPresent(number ->
                            this.sounds.keepClean(() -> positionProperty(number, Control.DEVICE_SEQUENCED).set(1)));
        }
    }

    /// Finds out whether nothing would be heard while the sequencers run.
    private boolean isIdle() {
        final var current = this.piece.get();
        return current.get(0, Control.RHYTHM_ON) < 0.5 && IntStream.range(0, Piece.DEVICES).noneMatch(number ->
                current.device(number).isOn() && (current.get(number, Control.DEVICE_SEQUENCED) > 0.5
                        || !current.device(number).held().isEmpty()));
    }

    /// {@return the step the sequencers play, from 0, or -1 while they stand}
    public int sequencerStep() {
        return this.engine.step();
    }

    /// Sets all steps of the sequencer of the chosen device to the lowest key and lets none of them sound.
    public void clearSequence() {
        for (var step = 0; step < Engine.STEPS; step++) {
            positionProperty(Control.step(step)).set(0);
            positionProperty(Control.gate(step)).set(0);
        }
    }

    /// Starts the envelopes of the chosen device by hand, as long as the button is held.
    ///
    /// @param held whether it is held
    public void setManualStart(final boolean held) {
        this.engine.setManualStart(getDevice(), held);
    }
}
