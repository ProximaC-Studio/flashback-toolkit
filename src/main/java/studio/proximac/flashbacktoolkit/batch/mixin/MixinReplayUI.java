package studio.proximac.flashbacktoolkit.batch.mixin;

import studio.proximac.flashbacktoolkit.batch.BatchExportWindow;
import studio.proximac.flashbacktoolkit.framing.FramingGuides;
import studio.proximac.flashbacktoolkit.cuts.CutEditor;
import studio.proximac.flashbacktoolkit.world.WorldConverter;
import com.moulberry.flashback.editor.ui.ReplayUI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the batch export window render every frame, right alongside
 * Flashback's own windows (StartExportWindow, PreferencesWindow, ...).
 */
@Mixin(value = ReplayUI.class, remap = false)
public class MixinReplayUI {

    @Inject(
            method = "drawOverlayInternal",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/moulberry/flashback/editor/ui/windows/ExportQueueWindow;render()V",
                    shift = At.Shift.AFTER
            )
    )
    private static void flashback_toolkit$renderBatchExportWindow(CallbackInfo ci) {
        BatchExportWindow.render();
        FramingGuides.render();
        CutEditor.render();
        WorldConverter.renderFrame();
    }
}
