package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Source-tick cut controls. The original replay and its keyframes remain untouched. */
public final class CutEditor {
    private static boolean open;
    private static volatile boolean preview = true;
    private static EditorScene selectedScene;
    private static CutRange selected;
    private static final int[] editStart = {0}, editEnd = {0};
    private static final Map<EditorScene, History> histories = new WeakHashMap<>();

    private static final class History {
        final ArrayDeque<List<CutRange>> undo = new ArrayDeque<>();
        final ArrayDeque<List<CutRange>> redo = new ArrayDeque<>();
    }

    private CutEditor() {}

    public static void open() { open = true; }
    public static boolean previewEnabled() { return preview; }

    public static void select(EditorScene scene, CutRange cut) {
        selectedScene = scene;
        selected = cut;
        if (cut != null) {
            editStart[0] = cut.start();
            editEnd[0] = cut.end();
        }
    }

    public static boolean isSelected(EditorScene scene, CutRange cut) {
        return selectedScene == scene && cut.equals(selected);
    }

    /** Add a two-second cut centered on the current playhead, or select an existing cut there. */
    public static void addAtPlayhead() {
        var replay = Flashback.getReplayServer();
        var state = EditorStateManager.getCurrent();
        if (replay == null || state == null || Flashback.isExporting()) return;
        int tick = replay.getReplayTick(), total = replay.getTotalReplayTicks();
        long stamp = state.acquireWrite();
        try {
            var scene = state.getCurrentScene(stamp);
            var cuts = ((CutSceneAccess) scene).toolkit$getCuts();
            CutRange cut = CutRanges.aroundPlayhead(cuts, tick, total, 20);
            if (cut == null) {
                ReplayUI.setInfoOverlayShort("No space for another cut here");
                return;
            }
            if (!cuts.contains(cut)) {
                var next = new ArrayList<>(cuts);
                next.add(cut);
                changeLocked(state, scene, CutRanges.normalize(next, total), false, false);
            }
            select(scene, cut);
        } finally {
            state.release(stamp);
        }
    }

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
        if (selectedScene != scene || (selected != null && !cuts.contains(selected))) {
            select(scene, null);
        }
        int tick = replay.getReplayTick();
        int total = replay.getTotalReplayTicks();
        boolean visible = ImGui.begin("Replay cuts");
        try {
            if (!visible) return;
            ImGui.text("Scene: " + (scene.name == null ? "Unnamed" : scene.name));
            ImGui.text("Playhead: " + tick + " ticks");
            if (ImGui.button("Add cut at playhead")) addAtPlayhead();
            ImGui.textWrapped("Drag the handles on the timeline to adjust each cut. Move the playhead and add another cut anywhere.");
            if (ImGui.checkbox("Skip cuts during playback", preview)) preview = !preview;
            ImGui.separator();
            if (ImGui.button("Undo cut")) change(state, scene, null, true, false);
            ImGui.sameLine();
            if (ImGui.button("Redo cut")) change(state, scene, null, false, true);
            for (int i = 0; i < cuts.size(); i++) {
                CutRange cut = cuts.get(i);
                ImGui.pushID(i);
                if (ImGui.button(isSelected(scene, cut) ? "Selected" : "Select")) select(scene, cut);
                ImGui.sameLine();
                ImGui.text(String.format("%.2f–%.2f s", cut.start() / 20f, cut.end() / 20f));
                ImGui.popID();
            }
            if (selectedScene == scene && selected != null && cuts.contains(selected)) {
                ImGui.separator();
                if (ImGui.button("Remove selected cut")) {
                    var next = new ArrayList<>(cuts);
                    next.remove(selected);
                    change(state, scene, next, false, false);
                    select(scene, null);
                } else if (ImGui.collapsingHeader("Advanced tick controls")) {
                    ImGuiHelper.inputInt("Start tick", editStart);
                    ImGuiHelper.inputInt("End tick", editEnd);
                    if (ImGui.button("Apply bounds") && editStart[0] >= 0 && editEnd[0] > editStart[0] && editEnd[0] <= total) {
                        var next = new ArrayList<>(cuts);
                        next.remove(selected);
                        CutRange replacement = new CutRange(editStart[0], editEnd[0]);
                        next.add(replacement);
                        var normalized = CutRanges.normalize(next, total);
                        change(state, scene, normalized, false, false);
                        select(scene, normalized.stream().filter(r -> r.contains(editStart[0])).findFirst().orElse(null));
                    }
                }
            }
            if (ImGui.button("Close")) open = false;
        } finally {
            ImGui.end();
        }
    }

    private static void change(EditorState state, EditorScene scene, List<CutRange> replacement,
                               boolean undo, boolean redo) {
        long stamp = state.acquireWrite();
        try {
            if (state.getCurrentScene(stamp) == scene) changeLocked(state, scene, replacement, undo, redo);
        } finally {
            state.release(stamp);
        }
    }

    /** Called with the scene write lock held, including by the timeline drag handler. */
    public static void changeLocked(EditorState state, EditorScene scene, List<CutRange> replacement,
                                    boolean undo, boolean redo) {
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
    }
}
