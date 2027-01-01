package studio.proximac.flashbacktoolkit;

import studio.proximac.flashbacktoolkit.cuts.CutFrameClock;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutMode;
import studio.proximac.flashbacktoolkit.cuts.CrossfadeClock;
import studio.proximac.flashbacktoolkit.cuts.CrossfadePixels;
import studio.proximac.flashbacktoolkit.cuts.MotionClock;
import studio.proximac.flashbacktoolkit.cuts.MotionMath;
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
        var video = new CutRange(10, 20, CutMode.CROSSFADE);
        var hard = new CutRange(20, 30, CutMode.HARD);
        var mixed = CutRanges.normalize(List.of(video, hard), 50);
        if (!mixed.equals(List.of(video, hard))
                || CutRanges.nextPlaybackTick(mixed, 15) != 30
                || CutRanges.nextPlaybackTick(mixed, 20) != 30
                || CutRanges.nextRetained(mixed, 15) != 30
                || !CutRanges.resize(mixed, video, true, 5, 50).equals(new CutRange(5, 20, CutMode.CROSSFADE))) {
            throw new AssertionError("Cut modes must survive editing and differ in playback");
        }
        var overlap = CutRanges.normalize(List.of(video, new CutRange(15, 25)), 50);
        if (!overlap.equals(List.of(video, new CutRange(20, 25)))) {
            throw new AssertionError("Mixed mode overlap: " + overlap);
        }
        if (CrossfadePixels.blend(0x00000000, 0xffffffff, 128) != 0x7f7f7f7f
                || CrossfadePixels.blend(0x12345678, 0xabcdef01, 0) != 0x12345678
                || CrossfadePixels.blend(0x12345678, 0xabcdef01, 256) != 0xabcdef01) {
            throw new AssertionError("Crossfade channel blending");
        }
        var motion = new MotionClock();
        var motionCuts = List.of(new CutRange(10, 20, CutMode.SMOOTH_MOVEMENT, 500), new CutRange(30, 40));
        if (motion.advance(motionCuts, 9, 0) || !motion.advance(motionCuts, 20, 1)
                || motion.weight() != 0 || motion.advance(motionCuts, 21, 1.25)
                || Math.abs(motion.weight() - 0.5) > 0.00001
                || motion.advance(motionCuts, 22, 1.5) || motion.weight() != 1
                || motion.advance(motionCuts, 40, 2) || motion.weight() != 1
                || MotionMath.angle(350, 10, 0.5) != 360
                || MotionMath.angle(10, 350, 0.5) != 0) {
            throw new AssertionError("Smooth movement timing and angles");
        }
        var clock = new CrossfadeClock(List.of(new CutRange(10, 20, CutMode.CROSSFADE, 500),
                new CutRange(40, 50)), 20);
        if (clock.advance(9) || clock.weight() != 1 || !clock.advance(20)
                || Math.abs(clock.weight() - 1.0 / 11) > 0.00001
                || clock.advance(21) || Math.abs(clock.weight() - 2.0 / 11) > 0.00001
                || clock.advance(50) || clock.weight() != 1) {
            throw new AssertionError("Crossfade timing and hard cut reset");
        }
        if (new CutRange(0, 1, CutMode.VIDEO_ONLY, 0).mode() != CutMode.CROSSFADE
                || new CutRange(0, 1, CutMode.VIDEO_ONLY, 0).fadeMillis() != 500) {
            throw new AssertionError("Legacy video-only cut migration");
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
