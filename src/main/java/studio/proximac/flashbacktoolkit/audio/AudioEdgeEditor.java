package studio.proximac.flashbacktoolkit.audio;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.Keyframe;
import com.moulberry.flashback.keyframe.impl.AudioKeyframe;
import com.moulberry.flashback.sound.FlashbackAudioBuffer;
import com.moulberry.flashback.sound.FlashbackAudioManager;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorSceneHistoryAction;
import com.moulberry.flashback.state.EditorSceneHistoryEntry;
import com.moulberry.flashback.state.EditorState;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiMouseButton;
import imgui.moulberry90.flag.ImGuiMouseCursor;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Coordinates timeline drawing and edits. Changes enter Flashback history on mouse release. */
public final class AudioEdgeEditor {
    private record Hit(TreeMap<Integer, Keyframe> keys, int tick, AudioTrim.Edge edge,
                       float scale, float distance, float duration) {}
    private record Drag(EditorScene scene, int track, int tick, AudioTrim.Edge edge, float mouseX,
                        float scale, float duration, int previous, int next,
                        AudioKeyframe original, AudioClipSettings settings) {}

    private static Hit hit;
    private static Drag drag;
    private static AudioTrim.Result preview;
    private static AudioKeyframe splitRequest;

    private AudioEdgeEditor() {}

    public static void frame(EditorScene scene, EditorState state, Runnable upgrade) {
        hit = null;
        if (drag != null && drag.scene != scene) {
            drag = null;
            preview = null;
        }
        if (drag != null) {
            int delta = Math.round((ReplayUI.getIO().getMousePosX() - drag.mouseX) * drag.scale);
            preview = AudioTrim.resize(drag.edge, drag.settings, drag.duration, drag.tick,
                    drag.previous, drag.next, delta);
            if (ImGui.isMouseDown(ImGuiMouseButton.Left)) {
                ImGui.setMouseCursor(ImGuiMouseCursor.ResizeEW);
            } else {
                Drag finished = drag;
                AudioTrim.Result result = preview;
                drag = null;
                preview = null;
                if (result != null && (result.tick() != finished.tick || !result.settings().equals(finished.settings))) {
                    upgrade.run();
                    applyTrim(scene, state, finished, result);
                }
            }
        }
        if (splitRequest != null) {
            AudioKeyframe request = splitRequest;
            splitRequest = null;
            if (com.moulberry.flashback.Flashback.getReplayServer() != null) {
                int tick = com.moulberry.flashback.Flashback.getReplayServer().getReplayTick();
                upgrade.run();
                AudioTimelineActions.splitClip(scene, state, request, tick);
            }
        }
    }

    private static void applyTrim(EditorScene scene, EditorState state, Drag d, AudioTrim.Result result) {
        if (d.track >= scene.keyframeTracks.size()) return;
        var track = scene.keyframeTracks.get(d.track);
        if (track.keyframesByTick.get(d.tick) != d.original) return;
        if (result.tick() != d.tick && track.keyframesByTick.containsKey(result.tick())) return;
        var changed = (AudioKeyframe) d.original.copy();
        ((AudioClipAccess) changed).toolkit$setSettings(result.settings());
        List<EditorSceneHistoryAction> undo = new ArrayList<>();
        List<EditorSceneHistoryAction> redo = new ArrayList<>();
        if (result.tick() != d.tick) {
            undo.add(new EditorSceneHistoryAction.RemoveKeyframe(track.keyframeType, d.track, result.tick()));
            redo.add(new EditorSceneHistoryAction.RemoveKeyframe(track.keyframeType, d.track, d.tick));
        }
        undo.add(new EditorSceneHistoryAction.SetKeyframe(track.keyframeType, d.track, d.tick, d.original.copy()));
        redo.add(new EditorSceneHistoryAction.SetKeyframe(track.keyframeType, d.track, result.tick(), changed));
        scene.push(new EditorSceneHistoryEntry(undo, redo, "Trim audio clip"));
        state.markDirty();
    }

    public static boolean begin(EditorScene scene) {
        if (hit == null || drag != null || !ImGui.isMouseClicked(ImGuiMouseButton.Left)) return false;
        for (int i = 0; i < scene.keyframeTracks.size(); i++) {
            var track = scene.keyframeTracks.get(i);
            if (!track.enabled || track.keyframesByTick != hit.keys) continue;
            if (!(track.keyframesByTick.get(hit.tick) instanceof AudioKeyframe audio)) return false;
            Integer previous = hit.keys.lowerKey(hit.tick);
            Integer next = hit.keys.higherKey(hit.tick);
            drag = new Drag(scene, i, hit.tick, hit.edge, ReplayUI.getIO().getMousePosX(),
                    hit.scale, hit.duration, previous == null ? -1 : previous, next == null ? -1 : next,
                    audio, ((AudioClipAccess) audio).toolkit$getSettings());
            preview = new AudioTrim.Result(hit.tick, drag.settings);
            return true;
        }
        return false;
    }

    public static void requestSplit(AudioKeyframe audio) { splitRequest = audio; }

    public static AudioClipSettings display(TreeMap<Integer, Keyframe> keys, int tick, AudioClipSettings fallback) {
        return drag != null && preview != null && drag.tick == tick && keys.get(tick) == drag.original
                ? preview.settings() : fallback;
    }

    public static float displayX(TreeMap<Integer, Keyframe> keys, int tick, float x, float scale) {
        return drag != null && preview != null && drag.tick == tick && keys.get(tick) == drag.original
                ? x + (preview.tick() - tick) / scale : x;
    }

    public static void handles(ImDrawList draw, TreeMap<Integer, Keyframe> keys, int tick,
                               float x, float endX, float y, float halfHeight, float scale,
                               float minX, float maxX, float duration) {
        if (endX - x < 2 || scale <= 0) return;
        float mx = ReplayUI.getIO().getMousePosX(), my = ReplayUI.getIO().getMousePosY();
        boolean active = drag != null && keys.get(tick) == drag.original;
        boolean hover = ImGui.isWindowHovered() && (!ImGui.isMouseDown(ImGuiMouseButton.Left) || ImGui.isMouseClicked(ImGuiMouseButton.Left))
                && my >= y - halfHeight && my <= y + halfHeight && mx >= minX && mx <= maxX;
        float leftDistance = Math.abs(mx - x), rightDistance = Math.abs(mx - endX);
        AudioTrim.Edge edge = leftDistance <= rightDistance ? AudioTrim.Edge.LEFT : AudioTrim.Edge.RIGHT;
        float distance = Math.min(leftDistance, rightDistance);
        boolean near = hover && distance <= 6 && (edge == AudioTrim.Edge.LEFT ? x >= minX : endX <= maxX);
        if (near && (hit == null || distance < hit.distance)) {
            hit = new Hit(keys, tick, edge, scale, distance, duration);
        }
        if (near || active) {
            if (near || active) ImGui.setMouseCursor(ImGuiMouseCursor.ResizeEW);
            int colour = 0xFFEEB45A;
            if (x >= minX && x <= maxX) {
                draw.addRectFilled(x - 2, y - halfHeight, x + 2, y + halfHeight, colour);
            }
            if (endX >= minX && endX <= maxX) {
                draw.addRectFilled(endX - 2, y - halfHeight, endX + 2, y + halfHeight, colour);
            }
        }
    }
}
