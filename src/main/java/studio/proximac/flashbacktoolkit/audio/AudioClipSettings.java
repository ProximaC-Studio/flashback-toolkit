package studio.proximac.flashbacktoolkit.audio;

/** Times are measured in source seconds. An end of zero means the end of the file. */
public record AudioClipSettings(float volume, float sourceStart, float sourceEnd,
                                float fadeIn, float fadeOut) {
    public static final AudioClipSettings DEFAULT = new AudioClipSettings(1, 0, 0, 0, 0);

    public AudioClipSettings {
        volume = finiteClamp(volume, 0, 2, 1);
        sourceStart = finiteClamp(sourceStart, 0, Float.MAX_VALUE, 0);
        sourceEnd = finiteClamp(sourceEnd, 0, Float.MAX_VALUE, 0);
        fadeIn = finiteClamp(fadeIn, 0, Float.MAX_VALUE, 0);
        fadeOut = finiteClamp(fadeOut, 0, Float.MAX_VALUE, 0);
    }

    private static float finiteClamp(float value, float min, float max, float fallback) {
        return Float.isFinite(value) ? Math.clamp(value, min, max) : fallback;
    }

    public float end(float sourceDuration) {
        return sourceEnd == 0 ? sourceDuration : Math.min(sourceEnd, sourceDuration);
    }

    public float duration(float sourceDuration) {
        return Math.max(0, end(sourceDuration) - sourceStart);
    }

    public float gain(float elapsed, float sourceDuration) {
        float length = duration(sourceDuration);
        if (elapsed < 0 || elapsed >= length) return 0;
        float in = fadeIn > 0 ? Math.min(1, elapsed / fadeIn) : 1;
        float out = fadeOut > 0 ? Math.min(1, (length - elapsed) / fadeOut) : 1;
        return volume * Math.min(in, out);
    }

    public AudioClipSettings withVolume(float v) { return new AudioClipSettings(v, sourceStart, sourceEnd, fadeIn, fadeOut); }
    public AudioClipSettings withStart(float v) { return new AudioClipSettings(volume, v, sourceEnd, fadeIn, fadeOut); }
    public AudioClipSettings withEnd(float v) { return new AudioClipSettings(volume, sourceStart, v, fadeIn, fadeOut); }
    public AudioClipSettings withFadeIn(float v) { return new AudioClipSettings(volume, sourceStart, sourceEnd, v, fadeOut); }
    public AudioClipSettings withFadeOut(float v) { return new AudioClipSettings(volume, sourceStart, sourceEnd, fadeIn, v); }
}
