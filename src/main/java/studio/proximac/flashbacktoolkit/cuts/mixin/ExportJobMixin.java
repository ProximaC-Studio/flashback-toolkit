package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.exporting.ExportJob;
import com.moulberry.flashback.exporting.VideoWriter;
import com.moulberry.flashback.exporting.SaveableFramebufferQueue;
import studio.proximac.flashbacktoolkit.cuts.ExportFrameAccess;
import studio.proximac.flashbacktoolkit.cuts.SmoothMotion;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.sound.FlashbackAudioManager;
import net.minecraft.client.Minecraft;
import com.moulberry.flashback.state.EditorState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.cuts.CutRange;
import studio.proximac.flashbacktoolkit.cuts.CutSceneAccess;
import studio.proximac.flashbacktoolkit.cuts.CutRanges;
import studio.proximac.flashbacktoolkit.cuts.ExportCuts;

import java.util.List;

@Mixin(value = ExportJob.class, remap = false)
public class ExportJobMixin {
    @Shadow @Final private ExportSettings settings;
    @Shadow private double currentTickDouble;
    @Shadow private void runClientTick(boolean frozen) { throw new AssertionError(); }
    @Unique private List<CutRange> toolkit$exportCuts = List.of();
    @Unique private double toolkit$lastSourceTick = Double.NaN;
    @Unique private long toolkit$frameIndex;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void toolkit$validate(CallbackInfo ci) {
        List<CutRange> cuts = toolkit$cuts(settings.editorState());
        toolkit$exportCuts = cuts;
        toolkit$lastSourceTick = Double.NaN;
        if (!cuts.isEmpty() && !ExportCuts.hasRetainedTick(cuts, settings.startTick(), settings.endTick())) {
            ReplayUI.setInfoOverlayShort("Export range is entirely removed by replay cuts");
            ci.cancel();
        }
    }

    @Inject(method = "doExport", at = @At("HEAD"))
    private void toolkit$configureFrames(VideoWriter writer, SaveableFramebufferQueue queue, CallbackInfo ci) {
        toolkit$frameIndex = 0;
        ((ExportFrameAccess) queue).toolkit$configure(toolkit$exportCuts, settings.framerate());
    }

    @Inject(method = "doExport", at = @At(value = "INVOKE",
            target = "Lcom/moulberry/flashback/exporting/ExportJob;setServerTickAndWait(Lcom/moulberry/flashback/playback/ReplayServer;IZ)V",
            shift = At.Shift.AFTER))
    private void toolkit$flushAtCut(VideoWriter writer, SaveableFramebufferQueue queue, CallbackInfo ci) {
        double sourceTick = settings.startTick() + currentTickDouble;
        ((ExportFrameAccess) queue).toolkit$sourceTick(sourceTick);
        SmoothMotion.exportFrame(toolkit$exportCuts, sourceTick, toolkit$frameIndex++ / Math.max(1, settings.framerate()));
        double previous = Double.isNaN(toolkit$lastSourceTick) ? settings.startTick() : toolkit$lastSourceTick;
        if (!toolkit$exportCuts.isEmpty() && CutRanges.crossesCut(toolkit$exportCuts, previous, sourceTick)) {
            // Process the replay packets at the new location before rendering its first frame.
            FlashbackAudioManager.stopAll();
            Minecraft.getInstance().particleEngine.clearParticles();
            runClientTick(false);
        }
        toolkit$lastSourceTick = sourceTick;
    }

    @Inject(method = "doExport", at = @At("RETURN"))
    private void toolkit$finishMotion(VideoWriter writer, SaveableFramebufferQueue queue, CallbackInfo ci) {
        SmoothMotion.finishExport();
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
