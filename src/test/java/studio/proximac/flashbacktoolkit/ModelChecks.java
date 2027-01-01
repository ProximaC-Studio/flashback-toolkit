package studio.proximac.flashbacktoolkit;

import studio.proximac.flashbacktoolkit.audio.AudioClipSettings;
import studio.proximac.flashbacktoolkit.audio.AudioTrim;
import studio.proximac.flashbacktoolkit.framing.FrameGeometry;
import studio.proximac.flashbacktoolkit.world.WorldRuleValues;
import studio.proximac.flashbacktoolkit.world.ScanSeek;

public final class ModelChecks {
    public static void main(String[] args) {
        CutChecks.run();
        if (ScanSeek.atTarget(4, 4, 20) || ScanSeek.atTarget(19, 20, 20)
                || ScanSeek.atTarget(20, 19, 20) || !ScanSeek.atTarget(20, 20, 20)) {
            throw new AssertionError("Replay scan must wait for the requested seek to finish");
        }
        var preserve = WorldRuleValues.PRESERVE_MAP;
        if (preserve.randomTickSpeed() != 0 || preserve.advanceTime() || preserve.spawnMobs()) {
            throw new AssertionError("Preserve map rules");
        }
        var bounded = new WorldRuleValues(-10, true, true, true, true, 5000, false,
                true, true, true, true, true, true, true, 999, -5);
        if (bounded.randomTickSpeed() != 0 || bounded.fireSpreadRadius() != 1000
                || bounded.respawnRadius() != 128 || bounded.snowAccumulationHeight() != 0) {
            throw new AssertionError("Game rule limits");
        }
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
        var left = AudioTrim.resize(AudioTrim.Edge.LEFT, clip, 10, 100, -1, -1, -20);
        if (left.tick() != 80) throw new AssertionError("Left extension tick");
        near(left.settings().sourceStart(), 1);
        near(left.settings().end(10), 8);
        var leftLimit = AudioTrim.resize(AudioTrim.Edge.LEFT, clip, 10, 100, 90, -1, -1000);
        if (leftLimit.tick() != 91) throw new AssertionError("Previous clip boundary");
        var right = AudioTrim.resize(AudioTrim.Edge.RIGHT, clip, 10, 100, -1, -1, 100);
        near(right.settings().end(10), 10);
        var rightLimit = AudioTrim.resize(AudioTrim.Edge.RIGHT, clip, 10, 100, -1, 180, 100);
        near(rightLimit.settings().end(10), 6);
        var shortClip = AudioTrim.resize(AudioTrim.Edge.RIGHT, clip, 10, 100, -1, -1, -1000);
        near(shortClip.settings().duration(10), 0.05f);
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
