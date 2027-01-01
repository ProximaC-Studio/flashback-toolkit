package studio.proximac.flashbacktoolkit.framing;

public final class FrameGeometry {
    private FrameGeometry() {}

    public record Rect(float x, float y, float width, float height) {}

    /** Fits the requested aspect ratio inside the available preview. */
    public static Rect fit(float x, float y, float width, float height, int ratioX, int ratioY) {
        if (width <= 0 || height <= 0 || ratioX <= 0 || ratioY <= 0) {
            throw new IllegalArgumentException("Dimensions and ratio must be positive");
        }
        float aspect = (float) ratioX / ratioY;
        float w = Math.min(width, height * aspect);
        float h = w / aspect;
        return new Rect(x + (width - w) / 2, y + (height - h) / 2, w, h);
    }
}
