package name.ulbricht.vco2.view;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;

import name.ulbricht.vco2.lesson.LessonStep;

/// Marks the controls and jacks that a step of the introduction is about.
final class Hint {

    private static final PseudoClass HINTED = PseudoClass.getPseudoClass("hinted");

    private Hint() {
    }

    /// Marks the controls and jacks of a step and takes the mark from all others.
    ///
    /// @param parent contains them
    /// @param step   the step
    static void show(final Parent parent, final LessonStep step) {
        for (final var child : parent.getChildrenUnmodifiable()) {
            mark(child, isNeeded(child, step));
        }
    }

    /// Finds out whether a step is about any of some controls and jacks.
    ///
    /// @param parent contains them
    /// @param step   the step
    /// @return `true` if [#show(Parent, LessonStep)] marks one of them
    static boolean concerns(final Parent parent, final LessonStep step) {
        return parent.getChildrenUnmodifiable().stream().anyMatch(child -> isNeeded(child, step));
    }

    private static boolean isNeeded(final Node node, final LessonStep step) {
        return node instanceof final PanelControl control && step.controls().contains(control.getControl())
                || node instanceof final JackView jack && step.jacks().contains(jack.getJack());
    }

    /// Takes all marks away.
    ///
    /// @param parent contains the controls and jacks
    static void hide(final Parent parent) {
        parent.getChildrenUnmodifiable().forEach(child -> mark(child, false));
    }

    /// Marks a node or takes its mark away.
    ///
    /// @param node   the node
    /// @param hinted whether it is marked
    static void mark(final Node node, final boolean hinted) {
        node.pseudoClassStateChanged(HINTED, hinted);
    }
}
