package studio.proximac.flashbacktoolkit.batch.mixin;

import com.moulberry.flashback.editor.ui.windows.StartExportWindow;
import imgui.moulberry90.type.ImString;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.batch.NativeExportPresets;

@Mixin(value = StartExportWindow.class, remap = false)
public class StartExportWindowMixin {
    @Shadow @Final private static ImString bitrate;

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lcom/moulberry/flashback/editor/ui/ImGuiHelper;separatorWithText(Ljava/lang/String;)V",
            ordinal = 0))
    private static void toolkit$presets(CallbackInfo ci) {
        NativeExportPresets.render(bitrate);
    }
}
