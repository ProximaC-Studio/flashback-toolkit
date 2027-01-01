package studio.proximac.flashbacktoolkit.cuts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CutRanges {
    private CutRanges() {}

    /** Sort and merge overlapping or adjacent ranges, clamping them to the recording. */
    public static List<CutRange> normalize(List<CutRange> ranges, int totalTicks) {
        if (ranges == null || totalTicks <= 0) return List.of();
        var sorted = new ArrayList<CutRange>();
        for (var range : ranges) {
            if (range == null) continue;
            int start = Math.clamp(range.start(), 0, totalTicks);
            int end = Math.clamp(range.end(), 0, totalTicks);
            if (end > start) sorted.add(new CutRange(start, end));
        }
        sorted.sort(Comparator.comparingInt(CutRange::start));
        var result = new ArrayList<CutRange>();
        for (var range : sorted) {
            if (result.isEmpty() || result.getLast().end() < range.start()) {
                result.add(range);
            } else {
                var previous = result.removeLast();
                result.add(new CutRange(previous.start(), Math.max(previous.end(), range.end())));
            }
        }
        return List.copyOf(result);
    }

    /** Return the first retained tick at or after the given tick. Ranges must be normalized. */
    public static int nextRetained(List<CutRange> ranges, int tick) {
        for (var range : ranges) {
            if (range.contains(tick)) tick = range.end();
            if (range.start() > tick) break;
        }
        return tick;
    }

    public static boolean crossesCut(List<CutRange> ranges, double previous, double current) {
        for (var range : ranges) {
            if (previous < range.end() && current >= range.end() && previous <= range.start()) return true;
            if (range.start() > current) break;
        }
        return false;
    }
}
