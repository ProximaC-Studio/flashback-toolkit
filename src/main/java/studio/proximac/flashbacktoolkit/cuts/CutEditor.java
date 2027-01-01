package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Source-tick cut controls. The original replay and its keyframes remain untouched. */
public final class CutEditor {
    private static boolean open;
    private static volatile boolean preview = true;
    private static EditorScene markedScene;
    private static final int[] start = {-1}, end = {-1};
    private static final Map<EditorScene, History> histories = new WeakHashMap<>();

    private static final class History {
        final ArrayDeque<List<CutRange>> undo = new ArrayDeque<>();
        final ArrayDeque<List<CutRange>> redo = new ArrayDeque<>();
    }

    private CutEditor() {}

    public static void open() { open = true; }
    public static boolean previewEnabled() { return preview; }

    public static void render() {
        if (!open) return;
        var replay = Flashback.getReplayServer();
        var state = EditorStateManager.getCurrent();
        if (replay == null || state == null || Flashback.isExporting()) return;
        EditorScene scene;
        List<CutRange> cuts;
        long stamp = state.acquireRead();
        try {
            scene = state.getCurrentScene(stamp);
            cuts = List.copyOf(((CutSceneAccess) scene).toolkit$getCuts());
        } finally {
            state.release(stamp);
        }
        if (markedScene != scene) {
            markedScene = scene;
            start[0] = end[0] = -1;
        }
        int tick = replay.getReplayTick();
        int total = replay.getTotalReplayTicks();
        boolean visible = ImGui.begin("Replay cuts");
        try {
            if (!visible) return;
            ImGui.text("Scene: " + (scene.name == null ? "Unnamed" : scene.name));
            ImGui.text("Playhead: " + tick + " ticks");
            if (ImGui.button("Mark cut start")) { start[0] = tick; end[0] = -1; }
            ImGui.sameLine();
            if (ImGui.button("Mark cut end")) end[0] = tick;
            ImGuiHelper.inputInt("Start tick", start);
            ImGuiHelper.inputInt("End tick", end);
            if (ImGui.button("Add cut")) {
                if (start[0] >= 0 && end[0] > start[0] && end[0] <= total) {
                    var next = new java.util.ArrayList<>(cuts);
                    next.add(new CutRange(start[0], end[0]));
                    change(state, scene, CutRanges.normalize(next, total), false, false);
                    start[0] = end[0] = -1;
                } else {
                    ReplayUI.setInfoOverlayShort("Choose a valid start and end within the replay");
                }
            }
            if (ImGui.checkbox("Skip cuts during playback", preview)) preview = !preview;
            ImGui.textWrapped("Exports always omit marked ranges. Paused seeking can inspect the original footage.");
            ImGui.separator();
            History history = histories.computeIfAbsent(scene, ignored -> new History());
            if (ImGui.button("Undo cut")) change(state, scene, null, true, false);
            ImGui.sameLine();
            if (ImGui.button("Redo cut")) change(state, scene, null, false, true);
            for (int i = 0; i < cuts.size(); i++) {
                CutRange cut = cuts.get(i);
                ImGui.pushID(i);
                ImGui.text(cut.start() + " – " + cut.end() + " ticks");
                ImGui.sameLine();
                if (ImGui.smallButton("Remove")) {
                    var next = new java.util.ArrayList<>(cuts);
                    next.remove(i);
                    change(state, scene, next, false, false);
                    ImGui.popID();
                    break;
                }
                ImGui.popID();
            }
            if (ImGui.button("Close")) open = false;
        } finally {
            ImGui.end();
        }
    }

    private static void change(com.moulberry.flashback.state.EditorState state, EditorScene scene,
                               List<CutRange> replacement, boolean undo, boolean redo) {
        long stamp = state.acquireWrite();
        try {
            if (state.getCurrentScene(stamp) != scene) return;
            var access = (CutSceneAccess) scene;
            var history = histories.computeIfAbsent(scene, ignored -> new History());
            var current = List.copyOf(access.toolkit$getCuts());
            List<CutRange> next;
            if (undo) {
                if (history.undo.isEmpty()) return;
                next = history.undo.removeLast();
                history.redo.addLast(current);
            } else if (redo) {
                if (history.redo.isEmpty()) return;
                next = history.redo.removeLast();
                history.undo.addLast(current);
            } else {
                if (current.equals(replacement)) return;
                history.undo.addLast(current);
                if (history.undo.size() > 256) history.undo.removeFirst();
                history.redo.clear();
                next = replacement;
            }
            access.toolkit$setCuts(next);
            state.markDirty();
        } finally {
            state.release(stamp);
        }
    }

    public static CutRange pendingRange(EditorScene scene) {
        return markedScene == scene && start[0] >= 0 && end[0] > start[0]
                ? new CutRange(start[0], end[0]) : null;
    }
}
