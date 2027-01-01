package studio.proximac.flashbacktoolkit.cuts;

import com.mojang.blaze3d.platform.NativeImage;
import org.lwjgl.system.MemoryUtil;

import java.util.List;

/** Blends downloaded RGBA frames before Flashback hands them to its encoder. */
public final class FrameCrossfade implements AutoCloseable {
    private final CrossfadeClock clock;
    private final boolean enabled;
    private NativeImage previous, outgoing;
    private boolean haveOutgoing;

    public FrameCrossfade(List<CutRange> cuts, double fps) {
        clock = new CrossfadeClock(cuts, fps);
        enabled = cuts.stream().anyMatch(c -> c.mode() == CutMode.CROSSFADE);
    }

    public void process(NativeImage image, double sourceTick) {
        if (!enabled || image.format() != NativeImage.Format.RGBA) return;
        if (previous != null && (previous.getWidth() != image.getWidth() || previous.getHeight() != image.getHeight())) {
            close();
        }
        boolean begin = clock.advance(sourceTick);
        if (begin && previous != null) {
            NativeImage spare = outgoing;
            outgoing = previous;
            previous = spare;
            haveOutgoing = true;
        }
        double weight = clock.weight();
        if (previous == null) previous = new NativeImage(image.format(), image.getWidth(), image.getHeight(), false);
        // Keep the unblended frame for the next cut, before modifying the encoder's image.
        previous.copyFrom(image);
        if (haveOutgoing && outgoing != null && weight < 1) {
            int w = Math.clamp((int) Math.round(weight * 256), 0, 256);
            long a = outgoing.getPointer(), b = image.getPointer();
            long pixels = (long) image.getWidth() * image.getHeight();
            for (long i = 0; i < pixels; i++, a += 4, b += 4) {
                int from = MemoryUtil.memGetInt(a), to = MemoryUtil.memGetInt(b);
                MemoryUtil.memPutInt(b, CrossfadePixels.blend(from, to, w));
            }
        }
        if (weight >= 1) haveOutgoing = false;
    }

    @Override public void close() {
        if (previous != null) previous.close();
        if (outgoing != null) outgoing.close();
        previous = null;
        outgoing = null;
        haveOutgoing = false;
    }
}
