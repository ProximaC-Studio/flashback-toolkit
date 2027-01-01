package studio.proximac.flashbacktoolkit.cuts;

/** Interpolation for render-only movement. Angles use the shortest path in degrees. */
public final class MotionMath {
    private MotionMath() {}

    public static double ease(double progress) {
        double t = Math.clamp(progress, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static double lerp(double from, double to, double weight) {
        return from + (to - from) * weight;
    }

    public static float angle(float from, float to, double weight) {
        double delta = (to - from) % 360;
        if (delta < -180) delta += 360;
        if (delta >= 180) delta -= 360;
        return (float) (from + delta * weight);
    }
}
