package name.ulbricht.vco2.patch;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import name.ulbricht.vco2.patch.PatchFormatException.Problem;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PatchFormatTest {

    @Test
    void readsWhatWasWritten() throws Exception {
        final var patch = Patch.INITIAL.with(Control.VCF_FREQUENCY, 1.0 / 3).with(Control.VCO1_LOW, 1)
                .withCable(Jack.HOLD, Jack.VCF_FM_IN_1).withCable(Jack.HOLD, Jack.VCF_FM_IN_2);
        final var output = new ByteArrayOutputStream();
        PatchFormat.write(patch, output);
        assertEquals(patch, PatchFormat.read(new ByteArrayInputStream(output.toByteArray())));
    }

    @Test
    void readsAPieceThatWasWritten() throws Exception {
        final var patch = Patch.INITIAL.with(Control.VCF_RING, 0.3).with(Control.DEVICE_PAN, 0.2)
                .withCable(Jack.HOLD, Jack.VCF_FM_IN_1);
        final var piece = Piece.of(patch).with(Control.TEMPO, 0.7)
                .with(2, new Device("Bäss = \\u0041 #1: ♪", patch, Set.of(48, 52, 55)));
        final var output = new ByteArrayOutputStream();
        PatchFormat.write(piece, output);
        assertEquals(piece, PatchFormat.read(new ByteArrayInputStream(output.toByteArray())));
    }

    /// Its place in the mix belongs to the piece.
    @Test
    void aSoundDoesNotKnowItsPlace() throws Exception {
        final var output = new ByteArrayOutputStream();
        PatchFormat.write(Patch.INITIAL.with(Control.DEVICE_LEVEL, 0.1).with(Control.DEVICE_ON, 0), output);
        assertEquals(Patch.INITIAL, PatchFormat.read(new ByteArrayInputStream(output.toByteArray())));
    }

    @Test
    void aDeviceThatIsNotMentionedIsOff() throws Exception {
        final var piece = assertInstanceOf(Piece.class, read("vco2.format=1\ncontrol.TEMPO=1\ndevice2.name=x\n"));
        assertEquals(1, piece.get(0, Control.TEMPO));
        assertEquals(List.of(false, true, false, false), piece.devices().stream().map(Device::isOn).toList());
    }

    @Test
    void whatIsMissingIsInitial() throws Exception {
        assertEquals(Patch.INITIAL.with(Control.VCF_RING, 0.25), read("vco2.format=1\r\ncontrol.VCF_RING = 0.25 \r\n"));
    }

    @ParameterizedTest
    @CsvSource(textBlock = """
            UNKNOWN_FORMAT, '',                 'control.VCF_RING=0.5'
            UNKNOWN_FORMAT, '',                 'vco2.format=2'
            UNKNOWN_FORMAT, '',                 'vco2.format=1\nx=\\u12'
            UNKNOWN_ENTRY,  control.WARP,       'vco2.format=1\ncontrol.WARP=0.5'
            UNKNOWN_ENTRY,  name,               'vco2.format=1\nname=x'
            INVALID_VALUE,  control.VCF_RING,   'vco2.format=1\ncontrol.VCF_RING=1.5'
            INVALID_VALUE,  control.VCF_RING,   'vco2.format=1\ncontrol.VCF_RING=NaN'
            INVALID_VALUE,  control.VCF_RING,   'vco2.format=1\ncontrol.VCF_RING=loud'
            UNKNOWN_ENTRY,  control.TEMPO,      'vco2.format=1\ncontrol.TEMPO=0.5'
            UNKNOWN_ENTRY,  control.DEVICE_ON,  'vco2.format=1\ncontrol.DEVICE_ON=1'
            UNKNOWN_ENTRY,  control.VCF_RING,   'vco2.format=1\ndevice1.name=x\ncontrol.VCF_RING=1'
            UNKNOWN_ENTRY,  device2.size,       'vco2.format=1\ndevice2.size=1'
            UNKNOWN_ENTRY,  device5.name,       'vco2.format=1\ndevice5.name=x'
            UNKNOWN_ENTRY,  device1.control.TEMPO, 'vco2.format=1\ndevice1.control.TEMPO=1'
            INVALID_VALUE,  device1.held,       'vco2.format=1\ndevice1.held=60 x'
            INVALID_VALUE,  device1.held,       'vco2.format=1\ndevice1.held=200'
            UNKNOWN_ENTRY,  cable.NOWHERE,      'vco2.format=1\ncable.NOWHERE=HOLD'
            INVALID_VALUE,  cable.HOLD,         'vco2.format=1\ncable.HOLD=VCF'
            INVALID_VALUE,  cable.VCF_FM_IN_1,  'vco2.format=1\ncable.VCF_FM_IN_1=VCF_FM_IN_2'
            INVALID_VALUE,  cable.VCF_FM_IN_1,  'vco2.format=1\ncable.VCF_FM_IN_1=TEN_VOLTS'
            """)
    void reportsWhatIsWrong(final Problem problem, final String entry, final String text) {
        final var exception = assertThrows(PatchFormatException.class, () -> read(text));
        assertEquals(problem, exception.problem());
        assertEquals(entry, exception.entry());
    }

    @Test
    void aHugeFileIsNoPatch() {
        final var text = "vco2.format=1\n" + "#".repeat(200_000);
        assertEquals(Problem.UNKNOWN_FORMAT,
                assertThrows(PatchFormatException.class, () -> read(text)).problem());
    }

    private static Contents read(final String text) throws IOException, PatchFormatException {
        return PatchFormat.read(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }
}
