package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import imgui.moulberry90.ImDrawList;
import imgui.moulberry90.ImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;
import studio.proximac.flashbacktoolkit.cuts.CutTimeline;

@Mixin(value = TimelineWindow.class, remap = false)
public abstract class TimelineCutsMixin {
    @Shadow private static EditorScene editorScene;
    @Shadow private static EditorState editorState;
    @Shadow private static float x, y, width;
    @Shadow private static int middleX, middleY, timestampHeight;
    @Shadow private static int replayTickToTimelineX(int tick) { throw new AssertionError(); }
    @Shadow private static int timelineDeltaToReplayTickDelta(float delta) { throw new AssertionError(); }
    @Shadow private static void upgradeToSceneWrite() { throw new AssertionError(); }

    @Inject(method = "renderInner", at = @At("HEAD"))
    private static void toolkit$frame(ReplayServer replay, FlashbackMeta metadata, CallbackInfo ci) {
        CutTimeline.frame(editorScene, editorState, replay.getTotalReplayTicks(),
                delta -> timelineDeltaToReplayTickDelta((float) delta), TimelineCutsMixin::upgradeToSceneWrite);
    }

    @Inject(method = "handleClick", at = @At("HEAD"), cancellable = true)
    private static void toolkit$click(ReplayServer replay, int total, float contentY, CallbackInfo ci) {
        if (CutTimeline.click(editorScene)) ci.cancel();
    }

    @Inject(method = "renderExportBar", at = @At("TAIL"))
    private static void toolkit$drawCuts(ImDrawList draw, CallbackInfo ci) {
        if (editorScene == null) return;
        float top = y + middleY - ReplayUI.scaleUi(10);
        float bottom = y + middleY - 3;
        float minX = x + middleX, maxX = x + width;
        for (var cut : ((CutSceneAccess) editorScene).toolkit$getCuts()) {
            var shown = CutTimeline.display(editorScene, cut);
            float left = x + replayTickToTimelineX(shown.start());
            float right = x + replayTickToTimelineX(shown.end());
            float a = Math.max(minX, left), b = Math.min(maxX, right);
            if (b > a) draw.addRectFilled(a, y + timestampHeight, b, top,
                    studio.proximac.flashbacktoolkit.cuts.CutEditor.isSelected(editorScene, cut)
                            ? 0x44538DFF : 0x303B4DDF);
            CutTimeline.draw(draw, editorScene, cut, left, right, y + timestampHeight, top, bottom, minX, maxX);
        }
    }
}
