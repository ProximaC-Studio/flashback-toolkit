package studio.proximac.flashbacktoolkit.batch.mixin;

import studio.proximac.flashbacktoolkit.batch.BatchExportWindow;
import studio.proximac.flashbacktoolkit.world.WorldConverter;
import studio.proximac.flashbacktoolkit.framing.FramingGuides;
import studio.proximac.flashbacktoolkit.cuts.CutEditor;
import studio.proximac.flashbacktoolkit.audio.AudioTimelineActions;
import com.moulberry.flashback.editor.ui.windows.MainMenuBar;
import imgui.moulberry90.ImGui;
import net.minecraft.client.resources.language.I18n;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Appends a "Queue All Scenes..." entry to Flashback's own main menu bar,
 * right after its stock items (File, Preferences, Player List, ...).
 */
@Mixin(value = MainMenuBar.class, remap = false)
public class MixinMainMenuBar {

    @Inject(method = "renderInner", at = @At("TAIL"))
    private static void flashback_toolkit$addQueueAllScenesButton(CallbackInfo ci) {
        if (ImGui.menuItem("Recording to world...")) WorldConverter.open();
        if (ImGui.menuItem("Add cut at playhead")) CutEditor.addAtPlayhead();
        if (ImGui.menuItem("Replay cuts...")) CutEditor.open();
        if (ImGui.menuItem("Split all audio at playhead")) AudioTimelineActions.splitAtPlayhead();
        if (ImGui.menuItem("Toolkit framing guides")) FramingGuides.toggleWindow();
        if (ImGui.menuItem(I18n.get("flashback_toolkit.menu.queue_all_scenes") + "##FlashbatchQueueAllScenes")) {
            BatchExportWindow.open();
        }
    }
}
