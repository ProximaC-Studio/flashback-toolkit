package studio.proximac.flashbacktoolkit.cuts;

import java.util.List;

/** Tracks a dissolve from the last outgoing frame into moving incoming frames. */
public final class CrossfadeClock {
    private final List<CutRange> cuts;
    private final double fps;
    private double previous = Double.NaN;
    private int frame, length;

    public CrossfadeClock(List<CutRange> cuts, double fps) {
        this.cuts = List.copyOf(cuts);
        this.fps = Math.max(1, fps);
    }

    /** Returns true when the outgoing frame must be captured from the previous frame. */
    public boolean advance(double sourceTick) {
        boolean begin = false;
        if (Double.isFinite(previous) && sourceTick > previous) {
            for (var cut : cuts) {
                if (previous < cut.end() && sourceTick >= cut.end()) {
                    length = cut.mode() == CutMode.CROSSFADE
                            ? Math.max(1, (int) Math.round(cut.fadeMillis() * fps / 1000)) : 0;
                    frame = 0;
                    begin = length > 0;
                }
                if (cut.end() > sourceTick) break;
            }
        } else if (Double.isFinite(previous) && sourceTick < previous) {
            length = 0;
            frame = 0;
        }
        previous = sourceTick;
        return begin;
    }

    /** Incoming frame weight, from 0 to 1. Call once per rendered frame. */
    public double weight() {
        if (frame >= length) return 1;
        return (double) ++frame / (length + 1);
    }
}
