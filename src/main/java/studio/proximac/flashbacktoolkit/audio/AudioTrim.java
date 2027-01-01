package studio.proximac.flashbacktoolkit.audio;

/** Trim a clip in whole replay ticks while retaining the original source file. */
public final class AudioTrim {
    public enum Edge { LEFT, RIGHT }
    public record Result(int tick, AudioClipSettings settings) {}

    private AudioTrim() {}

    public static Result resize(Edge edge, AudioClipSettings clip, float sourceDuration,
                                int tick, int previousTick, int nextTick, int delta) {
        float end = clip.end(sourceDuration);
        float duration = clip.duration(sourceDuration);
        if (duration < 0.05f) return new Result(tick, clip);
        if (edge == Edge.LEFT) {
            int min = Math.max(-tick, -(int) Math.floor(clip.sourceStart() * 20 + 0.0001f));
            if (previousTick >= 0) min = Math.max(min, previousTick + 1 - tick);
            int max = Math.max(0, (int) Math.floor(duration * 20 + 0.0001f) - 1);
            if (nextTick >= 0) max = Math.min(max, Math.max(0, nextTick - tick - 1));
            int shift = Math.clamp(delta, Math.min(min, 0), max);
            return new Result(tick + shift, clip.withStart(Math.max(0, clip.sourceStart() + shift / 20f)));
        }
        float minEnd = Math.min(end, clip.sourceStart() + 0.05f);
        float maxEnd = sourceDuration;
        if (nextTick >= 0) maxEnd = Math.min(maxEnd, clip.sourceStart() + (nextTick - tick) / 20f);
        maxEnd = Math.max(minEnd, maxEnd);
        float newEnd = Math.clamp(end + delta / 20f, minEnd, maxEnd);
        return new Result(tick, clip.withEnd(newEnd >= sourceDuration - 0.0001f ? 0 : newEnd));
    }
}
