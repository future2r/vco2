package name.ulbricht.vco2.patch;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PatchTest {

    @Test
    void missingControlsAreAtTheirInitialPosition() {
        for (final var control : Control.values()) {
            assertEquals(!control.isCommon(), Patch.INITIAL.positions().containsKey(control));
            assertEquals(control.initial(), Piece.of(Patch.INITIAL).get(0, control));
        }
        assertEquals(0.3, Patch.INITIAL.with(Control.VCA_GAIN, 0.3).get(Control.VCA_GAIN));
        assertEquals(0, Patch.INITIAL.get(Control.VCA_GAIN));
    }

    @Test
    void impossiblePositionsAreRefused() {
        for (final var position : new double[] {-0.1, 1.1, Double.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> Patch.INITIAL.with(Control.VCA_GAIN, position));
        }
    }

    @Test
    void aSharedControlDoesNotBelongToADevice() {
        assertThrows(IllegalArgumentException.class, () -> Patch.INITIAL.with(Control.TEMPO, 0.5));
    }

    @Test
    void aSoundTakesThePlaceOfAnother() {
        final var place = Patch.INITIAL.with(Control.DEVICE_LEVEL, 0.2).with(Control.DEVICE_PAN, 0.1)
                .with(Control.DEVICE_SEQUENCED, 1).with(Control.DEVICE_ON, 0).with(Control.VCF_RING, 0.4);
        assertEquals(place.with(Control.DEVICE_ON, 1).with(Control.VCF_RING, 0.9),
                Patch.INITIAL.with(Control.VCF_RING, 0.9).at(place));
    }

    @Test
    void anInputHoldsOneCable() {
        final var patch = Patch.INITIAL.withCable(Jack.HOLD, Jack.VCF_FM_IN_1).withCable(Jack.AR, Jack.VCF_FM_IN_1)
                .withCable(Jack.AR, Jack.VCA_IN_1);
        assertEquals(Map.of(Jack.VCF_FM_IN_1, Jack.AR, Jack.VCA_IN_1, Jack.AR), patch.cables());
        assertEquals(Map.of(Jack.VCA_IN_1, Jack.AR), patch.withoutCable(Jack.VCF_FM_IN_1).cables());
    }

    @Test
    void cablesLeadFromOutputsToInputs() {
        assertThrows(IllegalArgumentException.class, () -> Patch.INITIAL.withCable(Jack.VCF_IN_1, Jack.VCF_IN_2));
        assertThrows(IllegalArgumentException.class, () -> Patch.INITIAL.withCable(Jack.VCF, Jack.VCA));
        assertThrows(IllegalArgumentException.class, () -> Patch.INITIAL.withCable(Jack.TEN_VOLTS, Jack.VCF_IN_1));
    }

    @ParameterizedTest
    @EnumSource
    void theSourceOfAnInputIsAnOutput(final Jack jack) {
        jack.source().ifPresent(source -> assertTrue(jack.isInput() && !source.isInput()));
    }

    @ParameterizedTest
    @EnumSource
    void scalesConvertInBothDirections(final Scale scale) {
        for (var position = 0.0; position <= 1; position += 0.125) {
            assertEquals(position, scale.toPosition(scale.toValue(position)), 1e-12);
        }
        assertEquals(1, scale.toPosition(1e9));
        assertEquals(0, scale.toPosition(-1e9), "below the scale");
    }

    @Test
    void theLowestKeyIsC() {
        assertEquals(65.406, Scale.FREQUENCY.toValue(Control.VCO1_FREQUENCY.initial()), 0.001);
    }
}
