package studio.proximac.flashbacktoolkit.cuts.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.cuts.SmoothMotion;

@Mixin(Camera.class)
public abstract class CameraMotionMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void toolkit$smoothCamera(CallbackInfo ci) {
        Camera camera = (Camera) (Object) this;
        if (camera != Minecraft.getInstance().gameRenderer.getMainCamera()) return;
        var pose = SmoothMotion.camera(camera.position(), camera.yRot(), camera.xRot());
        if (pose.position() != camera.position()) {
            setPosition(pose.position());
            setRotation(pose.yaw(), pose.pitch());
        }
    }
}
