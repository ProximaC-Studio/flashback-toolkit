package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.state.EditorScene;
import imgui.moulberry90.ImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.cuts.CutEditor;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;

@Mixin(value = TimelineWindow.class, remap = false)
public abstract class TimelineCutsMixin {
    @Shadow private static EditorScene editorScene;
    @Shadow private static float x, y, width;
    @Shadow private static int middleX, middleY, timestampHeight;
    @Shadow private static int replayTickToTimelineX(int tick) { throw new AssertionError(); }

    @Inject(method = "renderExportBar", at = @At("TAIL"))
    private static void toolkit$drawCuts(CallbackInfo ci) {
        if (editorScene == null) return;
        for (CutRange cut : ((CutSceneAccess) editorScene).toolkit$getCuts()) {
            toolkit$drawRange(cut, 0x663B4DDF, 0xFF5368FF);
        }
        CutRange pending = CutEditor.pendingRange(editorScene);
        if (pending != null) toolkit$drawRange(pending, 0x6655CCFF, 0xFF55CCFF);
    }

    private static void toolkit$drawRange(CutRange cut, int fill, int line) {
        float left = Math.max(x + middleX, x + replayTickToTimelineX(cut.start()));
        float right = Math.min(x + width, x + replayTickToTimelineX(cut.end()));
        if (right <= left) return;
        var draw = ImGui.getWindowDrawList();
        draw.addRectFilled(left, y + timestampHeight, right, y + middleY, fill);
        draw.addLine(left, y + timestampHeight, left, y + middleY, line, 2);
        draw.addLine(right, y + timestampHeight, right, y + middleY, line, 2);
    }
}
