package name.ulbricht.vco2.view;

import javafx.beans.DefaultProperty;
import javafx.scene.Node;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/// Shows its content as large as possible without changing its proportions.
@DefaultProperty("content")
public final class FitPane extends Region {

    private final Scale scale = new Scale();
    private Node content;

    /// Creates a pane without content.
    public FitPane() {
        // the FXML file sets the content
    }

    /// {@return the content}
    public Node getContent() {
        return this.content;
    }

    /// Sets the content.
    ///
    /// @param newContent the content; it is laid out in its preferred size
    public void setContent(final Node newContent) {
        this.content = newContent;
        newContent.getTransforms().setAll(this.scale);
        getChildren().setAll(newContent);
    }

    @Override
    protected void layoutChildren() {
        if (this.content == null) {
            return;
        }
        final var width = this.content.prefWidth(-1);
        final var height = this.content.prefHeight(-1);
        final var factor = Math.min(getWidth() / width, getHeight() / height);
        this.scale.setX(factor);
        this.scale.setY(factor);
        this.content.resizeRelocate((getWidth() - width * factor) / 2, (getHeight() - height * factor) / 2,
                width, height);
    }

    /// {@return 0, because the content adapts to every size}
    ///
    /// @param height ignored
    @Override
    protected double computeMinWidth(final double height) {
        return 0;
    }

    /// {@return 0, because the content adapts to every size}
    ///
    /// @param width ignored
    @Override
    protected double computeMinHeight(final double width) {
        return 0;
    }
}
