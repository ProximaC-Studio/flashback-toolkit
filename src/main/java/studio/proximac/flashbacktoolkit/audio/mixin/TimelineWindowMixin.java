package studio.proximac.flashbacktoolkit.audio.mixin;

import com.moulberry.flashback.editor.ui.windows.TimelineWindow;
import com.moulberry.flashback.record.FlashbackMeta;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.audio.AudioEdgeEditor;

@Mixin(value = TimelineWindow.class, remap = false)
public abstract class TimelineWindowMixin {
    @Shadow private static EditorScene editorScene;
    @Shadow private static EditorState editorState;
    @Shadow private static void upgradeToSceneWrite() { throw new AssertionError(); }

    @Inject(method = "renderInner", at = @At("HEAD"))
    private static void toolkit$frame(ReplayServer replay, FlashbackMeta metadata, CallbackInfo ci) {
        AudioEdgeEditor.frame(editorScene, editorState, TimelineWindowMixin::upgradeToSceneWrite);
    }

    @Inject(method = "handleClick", at = @At("HEAD"), cancellable = true)
    private static void toolkit$edgeClick(ReplayServer replay, int totalTicks, float contentY, CallbackInfo ci) {
        if (AudioEdgeEditor.begin(editorScene)) ci.cancel();
    }
}
