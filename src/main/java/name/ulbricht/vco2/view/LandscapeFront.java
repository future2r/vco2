package name.ulbricht.vco2.view;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

/// Where the [Landscape] is cut off: a wall below the present sound, with a bright line on top.
final class LandscapeFront extends MeshView {

    private static final int BANDS = Landscape.BANDS;

    /// The bottom and the top of the wall, and the bottom and the top of the line.
    private static final int ROWS = 4;

    private static final double LINE = 2.5;

    /// How much higher than wide the line may be cut on a steep slope.
    private static final double STEEPEST = 6;

    private final TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
    private final float[] points = new float[3 * ROWS * BANDS];

    /// Creates a flat front.
    ///
    /// @param colors the colors of the wall, on the left, and of the line
    LandscapeFront(final Image colors) {
        final var normals = new float[this.points.length];
        final var places = new float[2 * ROWS * BANDS];
        for (var point = 0; point < ROWS * BANDS; point++) {
            normals[3 * point + 2] = -1;
            places[2 * point] = point < 2 * BANDS ? 0.25f : 0.75f;
            places[2 * point + 1] = 0.5f;
        }
        this.mesh.getPoints().setAll(this.points);
        this.mesh.getNormals().setAll(normals);
        this.mesh.getTexCoords().setAll(places);
        this.mesh.getFaces().setAll(LandscapeStrip.faces(ROWS));
        // it shines by itself, so that no light changes its colors
        final var material = new PhongMaterial(Color.BLACK);
        material.setSelfIlluminationMap(colors);
        setMaterial(material);
        setCullFace(CullFace.NONE);
        setMesh(this.mesh);
    }

    /// Shows the present sound.
    ///
    /// @param landscape the landscape
    void show(final Landscape landscape) {
        final var present = (long) landscape.now() + 1;
        for (var band = 0; band < BANDS; band++) {
            final var height = landscape.height(present, band) * LandscapeStrip.HEIGHT;
            final var next = landscape.height(present, Math.min(band + 1, BANDS - 1)) * LandscapeStrip.HEIGHT;
            final var before = landscape.height(present, Math.max(band - 1, 0)) * LandscapeStrip.HEIGHT;
            final var slope = (next - before) / (LandscapeStrip.x(2) - LandscapeStrip.x(0));
            final var line = LINE * Math.min(STEEPEST, Math.hypot(1, slope));
            set(0, band, 0);
            set(1, band, Math.max(0, height - line / 2));
            set(2, band, Math.max(0, height - line / 2));
            set(3, band, height + line / 2);
        }
        this.mesh.getPoints().set(0, this.points, 0, this.points.length);
    }

    private void set(final int row, final int band, final double height) {
        final var point = 3 * (row * BANDS + band);
        this.points[point] = (float) LandscapeStrip.x(band);
        this.points[point + 1] = (float) -height;
        // just in front of the landscape
        this.points[point + 2] = -1;
    }
}
