package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorStateManager;

public final class CutPreview {
    private static int requested = -1;

    private CutPreview() {}

    public static void tick() {
        var replay = Flashback.getReplayServer();
        if (!CutEditor.previewEnabled() || replay == null || replay.replayPaused || Flashback.isExporting()) {
            requested = -1;
            return;
        }
        var state = EditorStateManager.getCurrent();
        if (state == null) { requested = -1; return; }
        int tick = replay.getReplayTick();
        long stamp = state.acquireRead();
        int next;
        try {
            var scene = state.getCurrentScene(stamp);
            next = CutRanges.nextPlaybackTick(((CutSceneAccess) scene).toolkit$getCuts(), tick);
        } finally {
            state.release(stamp);
        }
        if (next != tick) {
            if (requested != next) {
                replay.goToReplayTick(next);
                requested = next;
            }
        } else {
            requested = -1;
        }
    }
}
