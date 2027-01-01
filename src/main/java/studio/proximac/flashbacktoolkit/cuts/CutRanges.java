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
            if (end > start) sorted.add(new CutRange(start, end, range.mode()));
        }
        sorted.sort(Comparator.comparingInt(CutRange::start));
        var result = new ArrayList<CutRange>();
        for (var range : sorted) {
            if (result.isEmpty() || result.getLast().end() < range.start()) {
                result.add(range);
                continue;
            }
            var previous = result.getLast();
            if (previous.mode() == range.mode()) {
                result.set(result.size() - 1, new CutRange(previous.start(), Math.max(previous.end(), range.end()), previous.mode()));
            } else if (range.end() > previous.end()) {
                // Earlier ranges take precedence where different modes overlap.
                result.add(new CutRange(previous.end(), range.end(), range.mode()));
            }
        }
        return List.copyOf(result);
    }

    /** Create a short cut around the playhead without overlapping an existing cut. */
    public static CutRange aroundPlayhead(List<CutRange> ranges, int tick, int total, int halfWidth) {
        if (total <= 0) return null;
        tick = Math.clamp(tick, 0, total);
        int lower = 0, upper = total;
        for (var range : ranges) {
            if (tick >= range.start() && tick <= range.end()) return range;
            if (range.end() < tick) lower = Math.max(lower, range.end() + 1);
            if (range.start() > tick) { upper = Math.min(upper, range.start() - 1); break; }
        }
        int start = (int) Math.max(lower, (long) tick - Math.max(1, halfWidth));
        int end = (int) Math.min(upper, (long) tick + Math.max(1, halfWidth));
        return end > start ? new CutRange(start, end) : null;
    }

    /** Resize one boundary without crossing another cut or the recording limits. */
    public static CutRange resize(List<CutRange> ranges, CutRange original, boolean left, int tick, int total) {
        int index = ranges.indexOf(original);
        if (index < 0) return original;
        int lower = index == 0 ? 0 : ranges.get(index - 1).end() + (ranges.get(index - 1).end() == original.start() ? 0 : 1);
        int upper = index == ranges.size() - 1 ? total : ranges.get(index + 1).start() - (ranges.get(index + 1).start() == original.end() ? 0 : 1);
        if (left) return new CutRange(Math.clamp(tick, lower, original.end() - 1), original.end(), original.mode());
        return new CutRange(original.start(), Math.clamp(tick, original.start() + 1, upper), original.mode());
    }

    /** Return the first retained tick at or after the given tick. Ranges must be normalized. */
    public static int nextRetained(List<CutRange> ranges, int tick) {
        for (var range : ranges) {
            if (range.contains(tick)) tick = range.end();
            if (range.start() > tick) break;
        }
        return tick;
    }

    /** Playback skips hard cuts only. Export removes ranges of both modes. */
    public static int nextPlaybackTick(List<CutRange> ranges, int tick) {
        for (var range : ranges) {
            if (range.start() > tick) break;
            if (range.mode() == CutMode.HARD && range.contains(tick)) tick = range.end();
        }
        return tick;
    }

    public static boolean crossesCut(List<CutRange> ranges, double previous, double current) {
        for (var range : ranges) {
            if (previous < range.end() && current >= range.end() && current > previous) return true;
            if (range.start() > current) break;
        }
        return false;
    }
}
