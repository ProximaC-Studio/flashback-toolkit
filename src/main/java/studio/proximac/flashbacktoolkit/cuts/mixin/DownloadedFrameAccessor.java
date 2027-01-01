package studio.proximac.flashbacktoolkit.cuts.mixin;

import com.mojang.blaze3d.platform.NativeImage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import studio.proximac.flashbacktoolkit.cuts.ExportImageAccess;

@Mixin(targets = "com.moulberry.flashback.exporting.SaveableFramebufferQueue$DownloadedFrame", remap = false)
public interface DownloadedFrameAccessor extends ExportImageAccess {
    @Override @Accessor("image") NativeImage toolkit$image();
}
