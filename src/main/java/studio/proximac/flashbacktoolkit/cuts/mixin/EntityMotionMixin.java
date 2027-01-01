package studio.proximac.flashbacktoolkit.cuts.mixin;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import studio.proximac.flashbacktoolkit.cuts.SmoothMotion;

@Mixin(EntityRenderDispatcher.class)
public class EntityMotionMixin {
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void toolkit$smoothEntity(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        SmoothMotion.applyEntity(entity, cir.getReturnValue());
    }

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void toolkit$includeMovingEntity(Entity entity, Frustum frustum, double x, double y, double z,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (SmoothMotion.hasOrigin(entity)) cir.setReturnValue(true);
    }
}
