package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.configuration.FlashbackConfigV1;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.type.ImString;

import java.util.List;

/** Preset controls inside Flashback's normal export window. */
public final class NativeExportPresets {
    private static ImString name;

    private NativeExportPresets() {}

    public static void render(ImString bitrate) {
        if (name == null) name = ImGuiHelper.createResizableImString("My preset");
        ImGuiHelper.separatorWithText("Toolkit presets");
        if (ImGui.beginCombo("Preset", "Choose preset")) {
            for (var profile : QuickExportProfiles.all()) {
                if (ImGui.selectable(profile.name() + "##builtin")) {
                    var settings = new BatchExportSettings();
                    profile.apply(settings);
                    apply(settings, bitrate, true);
                }
            }
            for (String saved : List.copyOf(ExportPresets.all().keySet())) {
                if (ImGui.selectable(saved + "##saved")) {
                    apply(ExportPresets.all().get(saved), bitrate, false);
                }
            }
            ImGui.endCombo();
        }
        ImGui.inputText("Preset name", name);
        ImGui.sameLine();
        if (ImGui.button("Save preset")) {
            String label = ImGuiHelper.getString(name).trim();
            if (!label.isEmpty()) ExportPresets.put(label, capture(bitrate));
        }
    }

    private static BatchExportSettings capture(ImString bitrate) {
        var settings = BatchExportSettings.seedFromFlashbackDefaults();
        settings.bitrateText = ImGuiHelper.getString(bitrate);
        return settings;
    }

    private static void apply(BatchExportSettings settings, ImString bitrate, boolean formatOnly) {
        FlashbackConfigV1.SubcategoryInternalExport config = Flashback.getConfig().internalExport;
        config.resolution = settings.resolution.clone();
        config.framerate = settings.framerate.clone();
        config.container = settings.container;
        config.videoCodec = settings.videoCodec;
        config.selectedVideoEncoder = settings.selectedVideoEncoder;
        config.useMaximumBitrate = settings.useMaximumBitrate;
        bitrate.set(settings.bitrateText == null ? "20m" : settings.bitrateText);
        if (formatOnly) config.transparentBackground = false;
        if (!formatOnly) {
            config.resetRng = settings.resetRng;
            config.ssaa = settings.ssaa;
            config.noGui = settings.noGui;
            config.transparentBackground = settings.transparentBackground;
            config.recordAudio = settings.recordAudio;
            config.stereoAudio = settings.stereoAudio;
            config.audioCodec = settings.audioCodec;
        }
    }
}
