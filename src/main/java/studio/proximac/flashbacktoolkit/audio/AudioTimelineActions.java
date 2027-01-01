package studio.proximac.flashbacktoolkit.audio;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.keyframe.impl.AudioKeyframe;
import com.moulberry.flashback.keyframe.types.AudioKeyframeType;
import com.moulberry.flashback.sound.FlashbackAudioBuffer;
import com.moulberry.flashback.sound.FlashbackAudioManager;
import com.moulberry.flashback.state.EditorSceneHistoryAction;
import com.moulberry.flashback.state.EditorSceneHistoryEntry;
import com.moulberry.flashback.state.EditorStateManager;

import java.util.ArrayList;
import java.util.List;

public final class AudioTimelineActions {
    private AudioTimelineActions() {}

    /** Split every active imported audio clip at the current replay playhead. */
    public static void splitAtPlayhead() {
        var state = EditorStateManager.getCurrent();
        var replay = Flashback.getReplayServer();
        if (state == null || replay == null) return;
        int tick = replay.getReplayTick();
        long stamp = state.acquireWrite();
        int count = 0;
        try {
            var scene = state.getCurrentScene(stamp);
            List<EditorSceneHistoryAction> undo = new ArrayList<>();
            List<EditorSceneHistoryAction> redo = new ArrayList<>();
            for (int i = 0; i < scene.keyframeTracks.size(); i++) {
                var track = scene.keyframeTracks.get(i);
                if (!track.enabled || track.keyframeType != AudioKeyframeType.INSTANCE
                        || track.keyframesByTick.containsKey(tick)) continue;
                var entry = track.keyframesByTick.floorEntry(tick);
                if (entry == null || !(entry.getValue() instanceof AudioKeyframe audio)) continue;
                if (!appendSplit(track.keyframeType, i, entry.getKey(), audio, tick, undo, redo)) continue;
                count++;
            }
            if (count > 0) {
                scene.push(new EditorSceneHistoryEntry(undo, redo, "Split audio clips"));
                state.markDirty();
            }
        } finally {
            state.release(stamp);
        }
        ReplayUI.setInfoOverlayShort(count == 0 ? "No audio clip at playhead" : "Split " + count + " audio clip(s)");
    }

    /** Called with the timeline's scene write lock held. */
    public static void splitClip(com.moulberry.flashback.state.EditorScene scene,
                                 com.moulberry.flashback.state.EditorState state,
                                 AudioKeyframe requested, int tick) {
        for (int i = 0; i < scene.keyframeTracks.size(); i++) {
            var track = scene.keyframeTracks.get(i);
            var entry = track.keyframesByTick.floorEntry(tick);
            if (!track.enabled || entry == null || entry.getValue() != requested || entry.getKey() == tick) continue;
            List<EditorSceneHistoryAction> undo = new ArrayList<>();
            List<EditorSceneHistoryAction> redo = new ArrayList<>();
            if (appendSplit(track.keyframeType, i, entry.getKey(), requested, tick, undo, redo)) {
                scene.push(new EditorSceneHistoryEntry(undo, redo, "Split audio clip"));
                state.markDirty();
                ReplayUI.setInfoOverlayShort("Audio clip split");
            }
            return;
        }
        ReplayUI.setInfoOverlayShort("Playhead is outside the selected audio clip");
    }

    private static boolean appendSplit(com.moulberry.flashback.keyframe.KeyframeType<?> type, int track,
                                       int start, AudioKeyframe audio, int tick,
                                       List<EditorSceneHistoryAction> undo, List<EditorSceneHistoryAction> redo) {
        var buffer = FlashbackAudioManager.getBuffer(audio.path);
        if (buffer == FlashbackAudioBuffer.EMPTY) return false;
        var settings = ((AudioClipAccess) audio).toolkit$getSettings();
        float elapsed = (tick - start) / 20f;
        if (elapsed <= 0 || elapsed >= settings.duration(buffer.durationInSeconds())) return false;
        float splitSource = settings.sourceStart() + elapsed;
        var left = (AudioKeyframe) audio.copy();
        var right = (AudioKeyframe) audio.copy();
        ((AudioClipAccess) left).toolkit$setSettings(settings.withEnd(splitSource).withFadeOut(0));
        ((AudioClipAccess) right).toolkit$setSettings(settings.withStart(splitSource).withFadeIn(0));
        undo.add(new EditorSceneHistoryAction.SetKeyframe(type, track, start, audio.copy()));
        undo.add(new EditorSceneHistoryAction.RemoveKeyframe(type, track, tick));
        redo.add(new EditorSceneHistoryAction.SetKeyframe(type, track, start, left));
        redo.add(new EditorSceneHistoryAction.SetKeyframe(type, track, tick, right));
        return true;
    }

}
