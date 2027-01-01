package studio.proximac.flashbacktoolkit;

import studio.proximac.flashbacktoolkit.audio.AudioClipSettings;
import studio.proximac.flashbacktoolkit.framing.FrameGeometry;

public final class ModelChecks {
    public static void main(String[] args) {
        var clip = new AudioClipSettings(0.8f, 2, 8, 2, 1);
        near(clip.duration(10), 6);
        near(clip.gain(0, 10), 0);
        near(clip.gain(1, 10), 0.4f);
        near(clip.gain(3, 10), 0.8f);
        near(clip.gain(5.5f, 10), 0.4f);
        near(clip.gain(6, 10), 0);
        near(AudioClipSettings.DEFAULT.duration(10), 10);
        near(new AudioClipSettings(1, 12, 8, 0, 0).duration(10), 0);
        near(new AudioClipSettings(Float.NaN, -1, 0, 0, 0).volume(), 1);
        var portrait = FrameGeometry.fit(0, 0, 1920, 1080, 9, 16);
        near(portrait.height(), 1080);
        near(portrait.width(), 607.5f);
        near(portrait.x(), 656.25f);
        var wide = FrameGeometry.fit(0, 0, 100, 100, 16, 9);
        near(wide.width(), 100);
        near(wide.height(), 56.25f);
        try {
            FrameGeometry.fit(0, 0, 10, 10, 0, 1);
            throw new AssertionError("Invalid ratio accepted");
        } catch (IllegalArgumentException expected) {}
    }

    private static void near(float actual, float expected) {
        if (Math.abs(actual - expected) > 0.001f || !Float.isFinite(actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }
}
