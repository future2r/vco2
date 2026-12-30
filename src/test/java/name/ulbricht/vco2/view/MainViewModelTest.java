package name.ulbricht.vco2.view;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import name.ulbricht.vco2.engine.Engine;
import name.ulbricht.vco2.patch.Control;
import name.ulbricht.vco2.patch.Jack;
import name.ulbricht.vco2.patch.Patch;
import name.ulbricht.vco2.patch.Scale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MainViewModelTest {

    private static Locale defaultLocale;

    private final Engine engine = new Engine();
    private final TestDialogs dialogs = new TestDialogs();
    private final MainViewModel viewModel = new MainViewModel(this.engine, this.dialogs);

    @TempDir
    private Path folder;

    @BeforeAll
    static void useEnglish() {
        defaultLocale = Locale.getDefault();
        Locale.setDefault(Locale.US);
    }

    @AfterAll
    static void restoreLocale() {
        Locale.setDefault(defaultLocale);
    }

    @Test
    void aPatchIsSetAsAWhole() {
        final var patch = Patch.INITIAL.with(Control.VCF_VCO1, 0.7).withCable(Jack.HOLD, Jack.VCF_FM_IN_1);
        this.viewModel.setPatch(patch);
        assertEquals(patch, this.viewModel.getPatch());
        assertTrue(this.viewModel.statusProperty().get().startsWith("Click two jacks"));
    }

    /// The engine has to hear every change: VCO 1 through the open amplifier.
    @Test
    void changesReachTheEngine() {
        this.viewModel.setPatch(Patch.INITIAL.with(Control.REVERB_LEFT, 0));
        this.viewModel.positionProperty(Control.VCF_VCO1).set(1);
        this.viewModel.positionProperty(Control.VCA_GAIN).set(1);
        assertTrue(peak() > 0.05);
        this.viewModel.choose(Jack.GATE);
        this.viewModel.choose(Jack.VCA_IN_1);
        peak();
        assertTrue(peak() < 0.001);
    }

    private float peak() {
        final var left = new float[Engine.BLOCK];
        final var right = new float[Engine.BLOCK];
        var peak = 0f;
        for (var block = 0; block < 400; block++) {
            this.engine.render(left, right);
            for (final var sample : left) {
                peak = block > 200 ? Math.max(peak, Math.abs(sample)) : 0;
            }
        }
        return peak;
    }

    @Test
    void thePanelShowsTheChosenDevice() {
        this.viewModel.positionProperty(Control.VCF_RING).set(0.4);
        this.viewModel.chooseDevice(2);
        assertEquals("Device 3: Basic Sound", this.viewModel.statusProperty().get());
        assertEquals(0, this.viewModel.positionProperty(Control.VCF_RING).get());
        this.viewModel.choose(Jack.HOLD);
        this.viewModel.choose(Jack.VCF_FM_IN_1);
        this.viewModel.choose(Jack.AR);
        this.viewModel.chooseDevice(0);
        assertEquals(Optional.empty(), this.viewModel.chosenJackProperty().get());
        assertEquals(Map.of(), this.viewModel.cablesProperty().get());
        assertEquals(0.4, this.viewModel.positionProperty(Control.VCF_RING).get());
        assertEquals(1, this.viewModel.getPiece().device(2).patch().cables().size());
        assertEquals(this.viewModel.positionProperty(0, Control.TEMPO),
                this.viewModel.positionProperty(3, Control.TEMPO));
    }

    @Test
    void aDeviceHasAName() {
        this.viewModel.chooseDevice(1);
        this.viewModel.rename(1, "Bass");
        this.viewModel.rename(1, " ");
        this.viewModel.askForName();
        assertEquals("Bass!", this.viewModel.getPiece().device(1).name());
        assertTrue(this.viewModel.sounds().dirtyProperty().get());
    }

    /// Something has to be heard after the start.
    @Test
    void theStartSwitchesTheSequencerOn() {
        this.viewModel.runningProperty().set(true);
        assertEquals(1, this.viewModel.positionProperty(Control.DEVICE_SEQUENCED).get());
        assertFalse(this.viewModel.sounds().dirtyProperty().get());
        peak();
        assertTrue(this.viewModel.sequencerStep() >= 0);
        this.viewModel.runningProperty().set(false);

        this.viewModel.positionProperty(Control.DEVICE_SEQUENCED).set(0);
        this.viewModel.positionProperty(Control.RHYTHM_ON).set(1);
        this.viewModel.runningProperty().set(true);
        assertEquals(0, this.viewModel.positionProperty(Control.DEVICE_SEQUENCED).get());
    }

    /// The chosen device may be off.
    @Test
    void theStartIsHeardWhicheverDeviceIsChosen() {
        final var spare = this.viewModel.getPiece().device(2);
        this.viewModel.chooseDevice(2);
        this.viewModel.runningProperty().set(true);
        assertEquals(1, this.viewModel.getPiece().get(0, Control.DEVICE_SEQUENCED));
        assertEquals(spare, this.viewModel.getPiece().device(2));
        assertFalse(this.viewModel.sounds().dirtyProperty().get());
    }

    @Test
    void aRecordingIsSavedOrDropped() {
        final var recording = this.viewModel.recording();
        final var file = this.folder.resolve("song");
        this.dialogs.chooseForRecording(file);
        recording.start();
        peak();
        assertTrue(recording.activeProperty().get() && recording.seconds() > 1);
        recording.stop();
        assertFalse(recording.activeProperty().get());
        assertTrue(Files.exists(this.folder.resolve("song.wav")));
        assertEquals(0, this.dialogs.questions());
        assertEquals(List.of(), this.dialogs.errors());
    }

    @Test
    void aRecordingIsNotDroppedWithoutAQuestion() {
        this.viewModel.recording().start();
        assertTrue(this.viewModel.confirmExit());
        assertFalse(this.viewModel.recording().activeProperty().get());
        assertEquals(1, this.dialogs.questions());
    }

    @Test
    void twoClicksPlugACable() {
        this.viewModel.choose(Jack.VCF_FM_IN_1);
        assertEquals(Optional.of(Jack.VCF_FM_IN_1), this.viewModel.chosenJackProperty().get());
        // the second end must be an output
        this.viewModel.choose(Jack.VCF_FM_IN_2);
        this.viewModel.choose(Jack.HOLD);
        assertEquals(Map.of(Jack.VCF_FM_IN_2, Jack.HOLD), this.viewModel.cablesProperty().get());
        assertEquals(Optional.empty(), this.viewModel.chosenJackProperty().get());

        // an output drives several inputs
        this.viewModel.choose(Jack.HOLD);
        this.viewModel.choose(Jack.VCO1_FM_IN_1);
        assertEquals(2, this.viewModel.cablesProperty().get().size());

        this.viewModel.choose(Jack.VCF_FM_IN_2);
        assertEquals(Map.of(Jack.VCO1_FM_IN_1, Jack.HOLD), this.viewModel.cablesProperty().get());
        this.viewModel.unplugAll();
        assertEquals(Map.of(), this.viewModel.cablesProperty().get());
    }

    @Test
    void aSecondClickOnTheSameJackCancels() {
        this.viewModel.choose(Jack.HOLD);
        this.viewModel.choose(Jack.HOLD);
        assertEquals(Optional.empty(), this.viewModel.chosenJackProperty().get());
        assertEquals(Map.of(), this.viewModel.cablesProperty().get());
    }

    @Test
    void aPulledPlugCanBePluggedInElsewhere() {
        this.viewModel.setPatch(Patch.INITIAL.withCable(Jack.HOLD, Jack.VCF_FM_IN_1));
        this.viewModel.pull(Jack.VCF_FM_IN_1);
        assertEquals(Optional.of(Jack.HOLD), this.viewModel.chosenJackProperty().get());
        this.viewModel.plug(Optional.of(Jack.VCO3_FM_IN_1));
        assertEquals(Map.of(Jack.VCO3_FM_IN_1, Jack.HOLD), this.viewModel.cablesProperty().get());
        this.viewModel.pull(Jack.VCO3_FM_IN_1);
        this.viewModel.plug(Optional.empty());
        assertEquals(Map.of(), this.viewModel.cablesProperty().get());
    }

    @Test
    void theStatusTellsWhatAControlDoes() {
        assertStatus("VCO 1 initial frequency: 440 Hz", Control.VCO1_FREQUENCY, Scale.FREQUENCY.toPosition(440));
        assertStatus("VCO 1 range: low frequency", Control.VCO1_LOW, 1);
        assertStatus("VCO 1 initial frequency: 0.03 Hz", Control.VCO1_FREQUENCY, 0);
        assertStatus("VCF initial frequency: 10 kHz", Control.VCF_FREQUENCY, 1);
        assertStatus("VCF fine tune: -200 cents", Control.VCF_FINE, 0);
        assertStatus("VCO 2 pulse width: 90%", Control.VCO2_WIDTH, 1);
        assertStatus("ADSR attack time: 2 ms", Control.ADSR_ATTACK, 0);
        assertStatus("ADSR release time: 10 s", Control.ADSR_RELEASE, 1);
        assertStatus("Mixer: pan: 50% left", Control.MIXER_PAN, 0.25);
        assertStatus("Mixer: pan: center", Control.MIXER_PAN, 0.5);
        assertStatus("Preamplifier range: ×1000", Control.PREAMP_RANGE, 1);
        assertStatus("Keyboard: variable tone interval: 0.5 volts per octave", Control.KEYBOARD_INTERVAL, 0.25);
    }

    /// Every control needs a description, for example the texts of its switch positions.
    @Test
    void everyControlHasADescription() {
        for (final var control : Control.values()) {
            this.viewModel.positionProperty(control).set(0.25);
            for (final var position : new double[] {1, 0}) {
                this.viewModel.positionProperty(control).set(position);
                assertTrue(this.viewModel.statusProperty().get().startsWith(control.label() + ": "));
            }
        }
    }

    private void assertStatus(final String expected, final Control control, final double position) {
        this.viewModel.positionProperty(control).set(position);
        assertEquals(expected, this.viewModel.statusProperty().get());
    }
}
