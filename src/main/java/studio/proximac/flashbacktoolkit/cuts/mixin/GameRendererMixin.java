package studio.proximac.flashbacktoolkit.cuts.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.cuts.PreviewCrossfade;
import studio.proximac.flashbacktoolkit.cuts.SmoothMotion;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "updateCamera", at = @At("HEAD"))
    private void toolkit$beginMotionFrame(DeltaTracker tracker, CallbackInfo ci) {
        SmoothMotion.beginFrame(tracker.getGameTimeDeltaPartialTick(true));
    }

    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void toolkit$previewCrossfade(DeltaTracker tracker, CallbackInfo ci) {
        PreviewCrossfade.render();
    }
}
