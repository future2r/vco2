package name.ulbricht.vco2.view;

import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.CullFace;
import javafx.scene.shape.MeshView;
import javafx.scene.shape.TriangleMesh;
import javafx.scene.shape.VertexFormat;

/// Some rows of the [Landscape]. To build the whole landscape anew for every picture would take too long: only the
/// strips at both ends change, all others just move on.
final class LandscapeStrip extends MeshView {

    /// How many rows further the next strip starts.
    static final int STEP = 10;

    /// The size of the landscape.
    static final double WIDTH = 1000;
    static final double HEIGHT = 230;
    static final double DEPTH = 900;

    private static final int BANDS = Landscape.BANDS;

    /// The last row is the first one of the next strip.
    private static final int POINTS = BANDS * (STEP + 1);
    private static final double COLUMN = WIDTH / (BANDS - 1);
    private static final double ROW = DEPTH / Landscape.ROWS;

    /// How bright the oldest rows are.
    private static final double OLDEST = 0.35;

    private final TriangleMesh mesh = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
    private final PhongMaterial material = new PhongMaterial();
    private final float[] points = new float[3 * POINTS];
    private final float[] normals = new float[3 * POINTS];
    private final float[] colors = new float[2 * POINTS];

    /// The number of the strip that does not change any more, or -1.
    private long finished = -1;

    /// Creates an empty strip.
    ///
    /// @param scale the colors of the heights, from left to right
    LandscapeStrip(final Image scale) {
        this.mesh.getPoints().setAll(this.points);
        this.mesh.getNormals().setAll(this.normals);
        this.mesh.getTexCoords().setAll(this.colors);
        this.mesh.getFaces().setAll(faces(STEP + 1));
        this.material.setDiffuseMap(scale);
        setMaterial(this.material);
        setCullFace(CullFace.NONE);
        setMesh(this.mesh);
    }

    /// Connects the points of a grid to triangles.
    ///
    /// @param rows the number of rows, each with a point for every frequency
    static int[] faces(final int rows) {
        final var faces = new int[(rows - 1) * (BANDS - 1) * 18];
        var next = 0;
        for (var row = 0; row < rows - 1; row++) {
            for (var band = 0; band < BANDS - 1; band++) {
                final var point = row * BANDS + band;
                final var behind = point + BANDS;
                for (final var corner : new int[] {point, point + 1, behind, point + 1, behind + 1, behind}) {
                    // the point, its normal and its color have the same number
                    faces[next++] = corner;
                    faces[next++] = corner;
                    faces[next++] = corner;
                }
            }
        }
        return faces;
    }

    /// Returns where a frequency is.
    ///
    /// @param band the number of the frequency
    /// @return the distance from the middle
    static double x(final int band) {
        return band * COLUMN - WIDTH / 2;
    }

    /// Forgets what is shown.
    void reset() {
        this.finished = -1;
    }

    /// Shows a part of the landscape.
    ///
    /// @param landscape the landscape
    /// @param number    the number of the strip; the first one starts with the row 0
    void show(final Landscape landscape, final long number) {
        final var first = number * STEP;
        setTranslateZ((landscape.now() - first) * ROW);
        final var age = landscape.age(first + STEP / 2) / Landscape.ROWS;
        this.material.setDiffuseColor(Color.gray(1 - (1 - OLDEST) * age));
        if (this.finished != number) {
            build(landscape, first);
            this.finished = first + STEP <= landscape.now() ? number : -1;
        }
        if (first < landscape.end()) {
            build(landscape, first);
        }
    }

    private void build(final Landscape landscape, final long first) {
        for (var row = 0; row <= STEP; row++) {
            for (var band = 0; band < BANDS; band++) {
                set(landscape, first, row, band);
            }
        }
        this.mesh.getPoints().set(0, this.points, 0, this.points.length);
        this.mesh.getNormals().set(0, this.normals, 0, this.normals.length);
        this.mesh.getTexCoords().set(0, this.colors, 0, this.colors.length);
    }

    private void set(final Landscape landscape, final long first, final int row, final int band) {
        final var point = row * BANDS + band;
        final var number = first + row;
        final var height = landscape.height(number, band);
        this.points[3 * point] = (float) x(band);
        this.points[3 * point + 1] = (float) (-height * HEIGHT);
        this.points[3 * point + 2] = (float) ((landscape.age(number) - landscape.now() + first) * ROW);

        // the normal is perpendicular to the slopes; only older rows are looked at, because they do not change
        final var left = landscape.height(number, Math.max(band - 1, 0));
        final var right = landscape.height(number, Math.min(band + 1, BANDS - 1));
        final var x = (left - right) * HEIGHT / (2 * COLUMN);
        final var z = (height - landscape.height(number - 1, band)) * HEIGHT / ROW;
        final var length = Math.sqrt(x * x + 1 + z * z);
        this.normals[3 * point] = (float) (x / length);
        this.normals[3 * point + 1] = (float) (-1 / length);
        this.normals[3 * point + 2] = (float) (z / length);

        // not up to the borders of the picture, where it would start again
        this.colors[2 * point] = 0.01f + 0.98f * height;
        this.colors[2 * point + 1] = 0.5f;
    }
}
