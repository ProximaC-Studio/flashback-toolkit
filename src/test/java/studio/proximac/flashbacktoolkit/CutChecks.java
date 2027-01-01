package studio.proximac.flashbacktoolkit;

import studio.proximac.flashbacktoolkit.cuts.CutFrameClock;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutMode;
import studio.proximac.flashbacktoolkit.cuts.CutRanges;

import java.util.List;

public final class CutChecks {
    public static void run() {
        var cuts = CutRanges.normalize(List.of(new CutRange(8, 12), new CutRange(4, 8),
                new CutRange(-5, 2), new CutRange(15, 14), new CutRange(18, 30)), 20);
        if (!cuts.equals(List.of(new CutRange(0, 2), new CutRange(4, 12), new CutRange(18, 20)))) {
            throw new AssertionError("Cut normalization: " + cuts);
        }
        if (CutRanges.nextRetained(cuts, 4) != 12 || CutRanges.nextRetained(cuts, 12) != 12) {
            throw new AssertionError("Half-open cut boundaries");
        }
        var existing = List.of(new CutRange(40, 60), new CutRange(100, 120));
        if (!new CutRange(10, 30).equals(CutRanges.aroundPlayhead(existing, 20, 200, 10))
                || !new CutRange(0, 20).equals(CutRanges.aroundPlayhead(existing, 0, 200, 20))
                || !new CutRange(40, 60).equals(CutRanges.aroundPlayhead(existing, 50, 200, 20))
                || !new CutRange(61, 99).equals(CutRanges.aroundPlayhead(existing, 80, 200, 20))) {
            throw new AssertionError("Playhead cut placement");
        }
        if (!new CutRange(61, 120).equals(CutRanges.resize(existing, existing.getLast(), true, 0, 200))
                || !new CutRange(100, 101).equals(CutRanges.resize(existing, existing.getLast(), false, 0, 200))
                || !new CutRange(40, 99).equals(CutRanges.resize(existing, existing.getFirst(), false, 200, 200))) {
            throw new AssertionError("Cut handle limits");
        }
        var video = new CutRange(10, 20, CutMode.VIDEO_ONLY);
        var hard = new CutRange(20, 30, CutMode.HARD);
        var mixed = CutRanges.normalize(List.of(video, hard), 50);
        if (!mixed.equals(List.of(video, hard))
                || CutRanges.nextPlaybackTick(mixed, 15) != 15
                || CutRanges.nextPlaybackTick(mixed, 20) != 30
                || CutRanges.nextRetained(mixed, 15) != 30
                || !CutRanges.resize(mixed, video, true, 5, 50).equals(new CutRange(5, 20, CutMode.VIDEO_ONLY))) {
            throw new AssertionError("Cut modes must survive editing and differ in playback");
        }
        var overlap = CutRanges.normalize(List.of(video, new CutRange(15, 25)), 50);
        if (!overlap.equals(List.of(video, new CutRange(20, 25)))) {
            throw new AssertionError("Mixed mode overlap: " + overlap);
        }
        var frames = java.util.stream.IntStream.range(0, 16)
                .mapToObj(i -> new CutFrameClock.Frame(i, i, false)).toList();
        var mapped = CutFrameClock.map(frames, cuts, 0, 20);
        if (mapped.size() != 6 || mapped.getFirst().sourceIndex() != 2
                || mapped.get(2).sourceIndex() != 12 || mapped.get(2).clientTick() != 2
                || mapped.getLast().clientTick() != 5) throw new AssertionError("Frame mapping: " + mapped);
        var sparse = List.of(new CutFrameClock.Frame(0, 0, false),
                new CutFrameClock.Frame(10, 10, false), new CutFrameClock.Frame(11, 11, false));
        var skipped = CutFrameClock.map(sparse, List.of(new CutRange(3, 5)), 0, 20);
        if (skipped.get(1).clientTick() != 1 || skipped.get(2).clientTick() != 2) {
            throw new AssertionError("Cut between sampled frames: " + skipped);
        }
        if (!CutFrameClock.map(frames, List.of(new CutRange(0, 20)), 0, 20).isEmpty()) {
            throw new AssertionError("Entirely removed export");
        }
    }
}
