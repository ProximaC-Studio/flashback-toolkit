package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiCol;
import imgui.moulberry90.flag.ImGuiCond;
import imgui.moulberry90.flag.ImGuiStyleVar;
import imgui.moulberry90.type.ImBoolean;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Source-tick cut controls. The original replay and its keyframes remain untouched. */
public final class CutEditor {
    private static final ImBoolean open = new ImBoolean(false);
    private static volatile boolean preview = true;
    private static EditorScene selectedScene;
    private static CutRange selected;
    private static final float[] fadeSeconds = {0.5f};
    private static final int[] editStart = {0}, editEnd = {0};
    private static final Map<EditorScene, History> histories = new WeakHashMap<>();

    private static final class History {
        final ArrayDeque<List<CutRange>> undo = new ArrayDeque<>();
        final ArrayDeque<List<CutRange>> redo = new ArrayDeque<>();
    }

    private CutEditor() {}

    public static void open() { open.set(true); }
    public static boolean previewEnabled() { return preview; }

    public static void select(EditorScene scene, CutRange cut) {
        selectedScene = scene;
        selected = cut;
        if (cut != null) {
            editStart[0] = cut.start();
            editEnd[0] = cut.end();
            fadeSeconds[0] = cut.fadeMillis() / 1000f;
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
        if (!open.get()) return;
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
        ImGui.setNextWindowSize(ReplayUI.scaleUi(390), ReplayUI.scaleUi(420), ImGuiCond.FirstUseEver);
        ImGui.setNextWindowSizeConstraints(ReplayUI.scaleUi(330), ReplayUI.scaleUi(280), 10000, 10000);
        boolean visible = ImGui.begin("Replay cuts", open);
        try {
            if (!visible) return;
            ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, ReplayUI.scaleUi(8), ReplayUI.scaleUi(8));
            try {
                ImGui.textDisabled(scene.name == null ? "Unnamed scene" : scene.name);
                ImGui.text(String.format(java.util.Locale.ROOT, "Playhead  %s", time(tick)));
                if (ImGui.button("Add cut at playhead", ImGui.getContentRegionAvailX(), ReplayUI.scaleUi(28))) {
                    addAtPlayhead();
                }
                if (ImGui.checkbox("Skip cuts during playback", preview)) preview = !preview;

                ImGui.separatorText("Cuts (" + cuts.size() + ")");
                renderList(state, scene, cuts);

                History history = histories.computeIfAbsent(scene, ignored -> new History());
                ImGui.beginDisabled(history.undo.isEmpty());
                if (ImGui.button("Undo")) change(state, scene, null, true, false);
                ImGui.endDisabled();
                ImGui.sameLine();
                ImGui.beginDisabled(history.redo.isEmpty());
                if (ImGui.button("Redo")) change(state, scene, null, false, true);
                ImGui.endDisabled();

                if (selectedScene == scene && selected != null && cuts.contains(selected)) {
                    ImGui.separatorText("Selected cut mode");
                    if (ImGui.radioButton("Hard cut", selected.mode() == CutMode.HARD)) {
                        setMode(state, scene, cuts, CutMode.HARD);
                        return;
                    }
                    ImGui.sameLine();
                    if (ImGui.radioButton("Crossfade", selected.mode() == CutMode.CROSSFADE)) {
                        setMode(state, scene, cuts, CutMode.CROSSFADE);
                        return;
                    }
                    if (ImGui.radioButton("Smooth movement", selected.mode() == CutMode.SMOOTH_MOVEMENT)) {
                        setMode(state, scene, cuts, CutMode.SMOOTH_MOVEMENT);
                        return;
                    }
                    if (selected.mode() == CutMode.CROSSFADE || selected.mode() == CutMode.SMOOTH_MOVEMENT) {
                        ImGui.sliderFloat("Transition duration (s)", fadeSeconds, 0.1f, 2.0f, "%.2f");
                        if (ImGui.isItemDeactivatedAfterEdit()) {
                            var replacement = new CutRange(selected.start(), selected.end(), selected.mode(),
                                    Math.round(fadeSeconds[0] * 1000));
                            var next = new ArrayList<>(cuts);
                            int index = next.indexOf(selected);
                            if (index >= 0) {
                                next.set(index, replacement);
                                change(state, scene, next, false, false);
                                select(scene, replacement);
                                return;
                            }
                        }
                    }
                }

                if (selectedScene == scene && selected != null && cuts.contains(selected)
                        && ImGui.collapsingHeader("Advanced tick controls")) {
                    ImGuiHelper.inputInt("Start tick", editStart);
                    ImGuiHelper.inputInt("End tick", editEnd);
                    if (ImGui.button("Apply bounds") && editStart[0] >= 0 && editEnd[0] > editStart[0] && editEnd[0] <= total) {
                        var next = new ArrayList<>(cuts);
                        next.remove(selected);
                        CutRange replacement = new CutRange(editStart[0], editEnd[0], selected.mode(), selected.fadeMillis());
                        next.add(replacement);
                        var normalized = CutRanges.normalize(next, total);
                        change(state, scene, normalized, false, false);
                        select(scene, normalized.stream().filter(r -> r.contains(editStart[0])).findFirst().orElse(null));
                    }
                }
            } finally {
                ImGui.popStyleVar();
            }
        } finally {
            ImGui.end();
        }
    }

    private static void renderList(EditorState state, EditorScene scene, List<CutRange> cuts) {
        float rowHeight = ImGui.getTextLineHeight() + ReplayUI.scaleUi(6);
        float spacing = ReplayUI.scaleUi(3);
        float contentHeight = cuts.size() * (rowHeight + spacing) + ReplayUI.scaleUi(12);
        float height = Math.max(ReplayUI.scaleUi(38), Math.min(contentHeight,
                Math.min(ReplayUI.scaleUi(210), ImGui.getContentRegionAvailY() - ReplayUI.scaleUi(72))));
        boolean visible = ImGui.beginChild("##CutList", 0, height, true);
        try {
            if (!visible) return;
            if (cuts.isEmpty()) {
                ImGui.textDisabled("No cuts yet");
                return;
            }
            ImGui.pushStyleVar(ImGuiStyleVar.ItemSpacing, ReplayUI.scaleUi(4), spacing);
            try {
                for (int i = 0; i < cuts.size(); i++) {
                    CutRange cut = cuts.get(i);
                    boolean active = isSelected(scene, cut);
                    ImGui.pushID(i);
                    try {
                        float deleteWidth = Math.max(ImGui.calcTextSizeX("X") + ReplayUI.scaleUi(6), ReplayUI.scaleUi(18));
                        float rowWidth = Math.max(1, ImGui.getContentRegionAvailX() - deleteWidth - ReplayUI.scaleUi(4));
                        ImGui.pushStyleColor(ImGuiCol.Header, 0.18f, 0.39f, 0.65f, 0.65f);
                        ImGui.pushStyleColor(ImGuiCol.HeaderHovered, 0.22f, 0.43f, 0.68f, 0.55f);
                        ImGui.pushStyleColor(ImGuiCol.HeaderActive, 0.23f, 0.48f, 0.76f, 0.8f);
                        boolean clicked;
                        try {
                            clicked = ImGui.selectable("##SelectCut", active, rowWidth, rowHeight);
                        } finally {
                            ImGui.popStyleColor(3);
                        }
                        float x = ImGui.getItemRectMinX(), y = ImGui.getItemRectMinY();
                        boolean hovered = ImGui.isItemHovered();
                        if (clicked) select(scene, cut);
                        String full = time(cut.start()) + " - " + time(cut.end());
                        String compact = shortTime(cut.start()) + " - " + shortTime(cut.end());
                        String label = full;
                        float inset = ReplayUI.scaleUi(5);
                        float available = Math.max(0, rowWidth - inset * 2);
                        if (ImGui.calcTextSizeX(label) > available) label = compact;
                        if (ImGui.calcTextSizeX(label) > available) label = "Cut " + (i + 1);
                        // Clip the label to the selection area even in very narrow windows.
                        ImGui.pushClipRect(x, y, x + rowWidth, y + rowHeight, true);
                        try {
                            ImGui.getWindowDrawList().addText(x + inset, y + (rowHeight - ImGui.getTextLineHeight()) / 2,
                                    0xFFE9E9EF, label);
                        } finally {
                            ImGui.popClipRect();
                        }
                        if (hovered) {
                            ImGui.setTooltip(String.format(java.util.Locale.ROOT, "Cut %d: %s (%.2f s)",
                                    i + 1, full, (cut.end() - cut.start()) / 20.0) + "\n"
                                    + switch (cut.mode()) {
                                        case HARD -> "Hard cut";
                                        case SMOOTH_MOVEMENT -> "Smooth movement";
                                        default -> "Crossfade";
                                    });
                        }
                        ImGui.sameLine();
                        ImGui.pushStyleColor(ImGuiCol.Button, 0.35f, 0.19f, 0.20f, 0.65f);
                        ImGui.pushStyleColor(ImGuiCol.ButtonHovered, 0.68f, 0.25f, 0.26f, 0.95f);
                        ImGui.pushStyleColor(ImGuiCol.ButtonActive, 0.75f, 0.26f, 0.27f, 1);
                        boolean remove;
                        try {
                            remove = ImGui.button("X", deleteWidth, rowHeight);
                            if (ImGui.isItemHovered()) ImGui.setTooltip("Delete cut and restore range");
                        } finally {
                            ImGui.popStyleColor(3);
                        }
                        if (remove) {
                            var next = new ArrayList<>(cuts);
                            next.remove(i);
                            change(state, scene, next, false, false);
                            if (active) select(scene, next.isEmpty() ? null : next.get(Math.min(i, next.size() - 1)));
                            break;
                        }
                    } finally {
                        ImGui.popID();
                    }
                }
            } finally {
                ImGui.popStyleVar();
            }
        } finally {
            ImGui.endChild();
        }
    }

    private static void setMode(EditorState state, EditorScene scene, List<CutRange> cuts, CutMode mode) {
        if (selected == null || selected.mode() == mode) return;
        var replacement = new CutRange(selected.start(), selected.end(), mode, selected.fadeMillis());
        var next = new ArrayList<>(cuts);
        int index = next.indexOf(selected);
        if (index < 0) return;
        next.set(index, replacement);
        change(state, scene, next, false, false);
        select(scene, replacement);
    }

    private static String shortTime(int ticks) {
        long seconds = Math.max(0, ticks / 20L);
        return String.format(java.util.Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60);
    }

    private static String time(int ticks) {
        long hundredths = Math.max(0L, (long) ticks * 5);
        return String.format(java.util.Locale.ROOT, "%02d:%02d.%02d",
                hundredths / 6000, (hundredths / 100) % 60, hundredths % 100);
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
