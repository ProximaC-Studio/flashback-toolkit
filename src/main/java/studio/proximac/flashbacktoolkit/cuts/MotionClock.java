package studio.proximac.flashbacktoolkit.cuts;

import java.util.List;

/** Detects a cut in source time and measures its transition in output seconds. */
public final class MotionClock {
    private double previous = Double.NaN, start, duration;
    private double weight = 1;

    public boolean advance(List<CutRange> cuts, double source, double seconds) {
        boolean begin = false;
        if (Double.isFinite(previous) && source < previous) duration = 0;
        if (Double.isFinite(previous) && source > previous) {
            for (var cut : cuts) {
                if (previous < cut.end() && source >= cut.end()) {
                    duration = cut.mode() == CutMode.SMOOTH_MOVEMENT ? cut.fadeMillis() / 1000.0 : 0;
                    start = seconds;
                    begin = duration > 0;
                }
                if (cut.end() > source) break;
            }
        }
        previous = source;
        weight = duration > 0 ? MotionMath.ease((seconds - start) / duration) : 1;
        if (weight >= 1) duration = 0;
        return begin;
    }

    public double weight() { return weight; }
}
