package studio.proximac.flashbacktoolkit.cuts;

/** A half-open interval in the original replay's ticks. */
public record CutRange(int start, int end) {
    public boolean contains(double tick) {
        return tick >= start && tick < end;
    }
}
