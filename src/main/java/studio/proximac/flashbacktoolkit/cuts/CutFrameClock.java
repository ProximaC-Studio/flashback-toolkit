package studio.proximac.flashbacktoolkit.cuts;

import java.util.ArrayList;
import java.util.List;

/** Maps sampled source frames to a continuous client clock while preserving source ticks. */
public final class CutFrameClock {
    public record Frame(double serverTick, double clientTick, boolean frozen) {}
    public record Mapped(int sourceIndex, double clientTick) {}

    private CutFrameClock() {}

    public static List<Mapped> map(List<Frame> frames, List<CutRange> cuts, int startTick, double fps) {
        var result = new ArrayList<Mapped>();
        double offset = 0;
        double previousServer = Double.NaN, previousClient = 0;
        boolean skipped = false;
        int cutIndex = 0;
        for (int i = 0; i < frames.size(); i++) {
            Frame frame = frames.get(i);
            double sourceTick = startTick + frame.serverTick();
            while (cutIndex < cuts.size() && sourceTick >= cuts.get(cutIndex).end()) cutIndex++;
            boolean removed = cutIndex < cuts.size() && cuts.get(cutIndex).contains(sourceTick);
            if (removed) { skipped = true; continue; }

            boolean jump = skipped || (!Double.isNaN(previousServer)
                    && CutRanges.crossesCut(cuts, previousServer, sourceTick));
            double client = frame.clientTick() - offset;
            if (result.isEmpty()) {
                offset = frame.clientTick();
                client = 0;
            } else if (jump) {
                double step = 20 / Math.max(1, fps);
                if (i + 1 < frames.size()) {
                    Frame next = frames.get(i + 1);
                    double nextSource = startTick + next.serverTick();
                    if (nextSource >= sourceTick && !CutRanges.crossesCut(cuts, sourceTick, nextSource)
                            && CutRanges.nextRetained(cuts, (int) nextSource) == (int) nextSource) {
                        step = Math.max(0, next.clientTick() - frame.clientTick());
                    }
                }
                client = previousClient + step;
                offset = frame.clientTick() - client;
            }
            result.add(new Mapped(i, client));
            previousServer = sourceTick;
            previousClient = client;
            skipped = false;
        }
        return result;
    }
}
