package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.moulberry.flashback.exporting.SaveableFramebufferQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.cuts.*;

import java.util.ArrayDeque;
import java.util.List;

@Mixin(value = SaveableFramebufferQueue.class, remap = false)
public class FramebufferQueueMixin implements ExportFrameAccess {
    @Unique private FrameCrossfade toolkit$fade;
    @Unique private double toolkit$tick;
    @Unique private final ArrayDeque<Double> toolkit$pendingTicks = new ArrayDeque<>();

    @Override public void toolkit$configure(List<CutRange> cuts, double fps) {
        if (toolkit$fade != null) toolkit$fade.close();
        toolkit$fade = new FrameCrossfade(cuts, fps);
        toolkit$pendingTicks.clear();
    }

    @Override public void toolkit$sourceTick(double tick) { toolkit$tick = tick; }

    @Inject(method = "startDownload", at = @At("HEAD"))
    private void toolkit$queueTick(CallbackInfo ci) {
        if (toolkit$fade != null) toolkit$pendingTicks.addLast(toolkit$tick);
    }

    @Inject(method = "finishDownload", at = @At("RETURN"))
    private void toolkit$blendDownloaded(boolean force, CallbackInfoReturnable<Object> cir) {
        if (cir.getReturnValue() == null || toolkit$fade == null) return;
        Double tick = toolkit$pendingTicks.pollFirst();
        if (tick != null) toolkit$fade.process(((ExportImageAccess) cir.getReturnValue()).toolkit$image(), tick);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void toolkit$close(CallbackInfo ci) {
        if (toolkit$fade != null) toolkit$fade.close();
        toolkit$fade = null;
        toolkit$pendingTicks.clear();
    }
}
