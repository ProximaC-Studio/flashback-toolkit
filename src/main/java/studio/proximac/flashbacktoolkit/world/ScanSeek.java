package studio.proximac.flashbacktoolkit.world;

/** Flashback can report intermediate target ticks while processing a seek. */
public final class ScanSeek {
    private ScanSeek() {}

    public static boolean atTarget(int processedTick, int targetTick, int requestedTick) {
        return processedTick == requestedTick && targetTick == requestedTick;
    }
}
