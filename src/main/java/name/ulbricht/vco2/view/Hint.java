package name.ulbricht.vco2.view;

import java.util.Optional;

import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;

import name.ulbricht.vco2.lesson.LessonStep;
import name.ulbricht.vco2.lesson.Place;
import name.ulbricht.vco2.patch.Marks;

/// Marks the controls and jacks that the introduction or an explanation is about.
final class Hint {

    private static final PseudoClass HINTED = PseudoClass.getPseudoClass("hinted");

    private Hint() {
    }

    /// Marks some controls and jacks and takes the mark from all others. Other nodes stay as they are.
    ///
    /// @param parent contains them
    /// @param marks  what to mark
    static void show(final Parent parent, final Marks marks) {
        for (final var child : parent.getChildrenUnmodifiable()) {
            if (child instanceof PanelControl || child instanceof JackView) {
                mark(child, isMarked(child, marks));
            }
        }
    }

    /// Finds out whether any of some controls and jacks is to be marked.
    ///
    /// @param parent contains them
    /// @param marks  what to mark
    /// @return `true` if [#show(Parent, Marks)] marks one of them
    static boolean concerns(final Parent parent, final Marks marks) {
        return parent.getChildrenUnmodifiable().stream().anyMatch(child -> isMarked(child, marks));
    }

    private static boolean isMarked(final Node node, final Marks marks) {
        return node instanceof final PanelControl control && marks.controls().contains(control.getControl())
                || node instanceof final JackView jack && marks.jacks().contains(jack.getJack());
    }

    /// Marks something else if a step of the introduction is about it.
    ///
    /// @param node  the node
    /// @param step  the step that is shown, or empty for none
    /// @param place what the node is
    static void mark(final Node node, final Optional<LessonStep> step, final Place place) {
        mark(node, step.filter(shown -> shown.places().contains(place)).isPresent());
    }

    /// Marks a node or takes its mark away.
    ///
    /// @param node   the node
    /// @param hinted whether it is marked
    private static void mark(final Node node, final boolean hinted) {
        node.pseudoClassStateChanged(HINTED, hinted);
    }
}
