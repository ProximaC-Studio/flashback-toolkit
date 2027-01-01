package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiMouseButton;
import imgui.moulberry90.flag.ImGuiMouseCursor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleToIntFunction;

/** Interaction with the cut handles in the timeline ruler. */
public final class CutTimeline {
    private record Hit(CutRange cut, boolean left, boolean edge, float distance) {}
    private record Drag(EditorScene scene, List<CutRange> cuts, CutRange cut,
                        boolean left, float mouseX) {}
    private static Hit hit;
    private static Drag drag;
    private static CutRange preview;

    private CutTimeline() {}

    public static void frame(EditorScene scene, EditorState state, int total,
                             DoubleToIntFunction deltaToTicks, Runnable upgrade) {
        hit = null;
        if (drag == null) return;
        if (drag.scene != scene || !((CutSceneAccess) scene).toolkit$getCuts().equals(drag.cuts)) {
            drag = null;
            preview = null;
            return;
        }
        int delta = deltaToTicks.applyAsInt(ReplayUI.getIO().getMousePosX() - drag.mouseX);
        int target = drag.left ? drag.cut.start() + delta : drag.cut.end() + delta;
        preview = CutRanges.resize(drag.cuts, drag.cut, drag.left, target, total);
        if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
            ImGui.setMouseCursor(ImGuiMouseCursor.ResizeEW);
            return;
        }
        Drag finished = drag;
        CutRange result = preview;
        drag = null;
        preview = null;
        if (!result.equals(finished.cut)) {
            upgrade.run();
            if (((CutSceneAccess) scene).toolkit$getCuts().equals(finished.cuts)) {
                var next = new ArrayList<>(finished.cuts);
                next.set(next.indexOf(finished.cut), result);
                CutEditor.changeLocked(state, scene, next, false, false);
                CutEditor.select(scene, result);
            }
        }
    }

    public static boolean click(EditorScene scene) {
        if (hit == null || drag != null || !ImGui.isMouseClicked(ImGuiMouseButton.Left)) return false;
        CutEditor.select(scene, hit.cut);
        if (hit.edge) {
            var cuts = List.copyOf(((CutSceneAccess) scene).toolkit$getCuts());
            drag = new Drag(scene, cuts, hit.cut, hit.left, ReplayUI.getIO().getMousePosX());
            preview = hit.cut;
        }
        return true;
    }

    public static CutRange display(EditorScene scene, CutRange cut) {
        return drag != null && drag.scene == scene && drag.cut.equals(cut) && preview != null ? preview : cut;
    }

    public static void draw(ImDrawList draw, EditorScene scene, CutRange cut, float left, float right,
                            float hitTop, float top, float bottom, float minX, float maxX) {
        if (right < minX || left > maxX || right <= left) return;
        boolean selected = CutEditor.isSelected(scene, cut) || (drag != null && drag.scene == scene && drag.cut.equals(cut));
        float a = Math.max(minX, left), b = Math.min(maxX, right);
        int fill = switch (cut.mode()) {
            case CROSSFADE -> selected ? 0x8058C58A : 0x66449B69;
            case SMOOTH_MOVEMENT -> selected ? 0x80F0AA57 : 0x66D28C3F;
            default -> selected ? 0x80538DFF : 0x663B4DDF;
        };
        int line = switch (cut.mode()) {
            case CROSSFADE -> selected ? 0xFF86E5AB : 0xFF60B882;
            case SMOOTH_MOVEMENT -> selected ? 0xFF8FD1FF : 0xFF63ACF0;
            default -> selected ? 0xFF75B9FF : 0xFF5368FF;
        };
        draw.addRectFilled(a, top, b, bottom, fill);
        draw.addLine(a, top, b, top, line, 2);
        draw.addLine(a, bottom, b, bottom, line, 2);
        handle(draw, left, hitTop, top, bottom, minX, maxX, line);
        handle(draw, right, hitTop, top, bottom, minX, maxX, line);

        float mx = ReplayUI.getIO().getMousePosX(), my = ReplayUI.getIO().getMousePosY();
        if (!ImGui.isWindowHovered() || (ImGui.isMouseDown(ImGuiMouseButton.Left)
                && !ImGui.isMouseClicked(ImGuiMouseButton.Left)) || mx < minX || mx > maxX
                || my < hitTop || my > bottom + 3 || mx < a - 6 || mx > b + 6) return;
        float dl = left >= minX ? Math.abs(mx - left) : Float.MAX_VALUE;
        float dr = right <= maxX ? Math.abs(mx - right) : Float.MAX_VALUE;
        boolean edge = Math.min(dl, dr) <= 7;
        if (!edge && my < top - 3) return;
        float distance = edge ? Math.min(dl, dr) : 1000;
        if (hit == null || distance < hit.distance) hit = new Hit(cut, dl <= dr, edge, distance);
        if (edge) ImGui.setMouseCursor(ImGuiMouseCursor.ResizeEW);
    }

    private static void handle(ImDrawList draw, float x, float hitTop, float top, float bottom,
                               float minX, float maxX, int colour) {
        if (x < minX || x > maxX) return;
        draw.addLine(x, hitTop, x, bottom, colour, 1);
        draw.addRectFilled(Math.max(minX, x - 3), top - 2, Math.min(maxX, x + 3), bottom + 2, colour, 2);
        draw.addLine(x, top + 1, x, bottom - 1, 0xFF34343A, 1);
    }
}
