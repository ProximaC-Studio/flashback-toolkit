package studio.proximac.flashbacktoolkit.cuts;

/** A half-open interval in the original replay's ticks. */
public record CutRange(int start, int end, CutMode mode) {
    public CutRange {
        if (mode == null) mode = CutMode.HARD;
    }

    public CutRange(int start, int end) {
        this(start, end, CutMode.HARD);
    }

    public boolean contains(double tick) {
        return tick >= start && tick < end;
    }
}
