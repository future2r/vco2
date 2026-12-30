package name.ulbricht.vco2.view;

import java.util.stream.Stream;

import javafx.scene.Parent;

/// Connects controls with the view model.
final class PanelControls {

    private PanelControls() {
    }

    /// Connects all controls below a node with the chosen device.
    ///
    /// @param parent    the node
    /// @param viewModel holds the positions
    static void connect(final Parent parent, final MainViewModel viewModel) {
        final var controls = below(parent).toList();
        controls.forEach(control -> bind(control, viewModel, viewModel.getDevice()));
        viewModel.deviceProperty().subscribe((before, after) -> controls.forEach(control -> {
            control.valueProperty()
                    .unbindBidirectional(viewModel.positionProperty(before.intValue(), control.getControl()));
            bind(control, viewModel, after.intValue());
        }));
    }

    /// Connects all controls below a node with one device.
    ///
    /// @param parent    the node
    /// @param viewModel holds the positions
    /// @param device    the number of the device from 0
    static void connect(final Parent parent, final MainViewModel viewModel, final int device) {
        below(parent).forEach(control -> bind(control, viewModel, device));
    }

    private static Stream<PanelControl> below(final Parent parent) {
        return parent.getChildrenUnmodifiable().stream().flatMap(child -> switch (child) {
            case final PanelControl control -> Stream.of(control);
            case final Parent inner -> below(inner);
            default -> Stream.empty();
        });
    }

    private static void bind(final PanelControl control, final MainViewModel viewModel, final int device) {
        control.valueProperty().bindBidirectional(viewModel.positionProperty(device, control.getControl()));
    }
}
