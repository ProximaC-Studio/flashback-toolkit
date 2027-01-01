package studio.proximac.flashbacktoolkit.cuts;

/** A half-open interval in the original replay's ticks. */
public record CutRange(int start, int end, CutMode mode, int fadeMillis) {
    public static final int DEFAULT_FADE_MS = 500;

    public CutRange {
        if (mode == null) mode = CutMode.HARD;
        if (mode == CutMode.VIDEO_ONLY) mode = CutMode.CROSSFADE;
        fadeMillis = fadeMillis <= 0 ? DEFAULT_FADE_MS : Math.clamp(fadeMillis, 100, 2000);
    }

    public CutRange(int start, int end, CutMode mode) {
        this(start, end, mode, DEFAULT_FADE_MS);
    }

    public CutRange(int start, int end) {
        this(start, end, CutMode.HARD);
    }

    public boolean contains(double tick) {
        return tick >= start && tick < end;
    }
}
