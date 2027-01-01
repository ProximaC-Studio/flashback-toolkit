package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.exporting.ExportJob;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.state.EditorState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;
import studio.proximac.flashbacktoolkit.cuts.ExportCuts;

import java.util.List;

@Mixin(value = ExportJob.class, remap = false)
public class ExportJobMixin {
    @Shadow @Final private ExportSettings settings;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void toolkit$validate(CallbackInfo ci) {
        List<CutRange> cuts = toolkit$cuts(settings.editorState());
        if (!cuts.isEmpty() && !ExportCuts.hasRetainedTick(cuts, settings.startTick(), settings.endTick())) {
            ReplayUI.setInfoOverlayShort("Export range is entirely removed by replay cuts");
            ci.cancel();
        }
    }

    @Inject(method = "calculateTicks", at = @At("RETURN"), cancellable = true)
    private static void toolkit$filterFrames(EditorState state, int start, int end, double fps,
                                              CallbackInfoReturnable<List<?>> cir) {
        List<CutRange> cuts = toolkit$cuts(state);
        if (!cuts.isEmpty()) cir.setReturnValue(ExportCuts.filter(cir.getReturnValue(), cuts, start, fps));
    }

    private static List<CutRange> toolkit$cuts(EditorState state) {
        long stamp = state.acquireRead();
        try {
            return List.copyOf(((CutSceneAccess) state.getCurrentScene(stamp)).toolkit$getCuts());
        } finally {
            state.release(stamp);
        }
    }
}
