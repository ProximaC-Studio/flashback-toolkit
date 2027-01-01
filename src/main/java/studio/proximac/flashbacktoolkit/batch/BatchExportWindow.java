package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.combo_options.AudioCodec;
import com.moulberry.flashback.combo_options.ExportProjection;
import com.moulberry.flashback.combo_options.VideoCodec;
import com.moulberry.flashback.combo_options.VideoContainer;
import com.moulberry.flashback.editor.ui.ImGuiHelper;
import com.moulberry.flashback.editor.ui.ReplayUI;
import com.moulberry.flashback.utils.AsyncFileDialogs;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import imgui.moulberry90.ImGui;
import imgui.moulberry90.flag.ImGuiWindowFlags;
import imgui.moulberry90.type.ImString;
import net.minecraft.client.resources.language.I18n;

import java.util.Arrays;
import java.util.List;

/**
 * Batch export window, opened from the "Queue All Scenes..." entry that this
 * mod adds to Flashback's main menu bar (see MixinMainMenuBar). Styled after
 * Flashback's own StartExportWindow/PreferencesWindow popups so it looks and
 * behaves like a native part of the replay editor.
 * <p>
 * Pressing "Queue All Scenes" here does exactly what the mod's original,
 * parameter-less button used to do - it queues one job per included scene -
 * except every option below is used instead of Flashback's own export
 * defaults.
 */
public final class BatchExportWindow {

    private static boolean open = false;
    private static boolean close = false;
    private static boolean initialized = false;

    private static BatchExportSettings settings;
    private static ImString filenamePatternField;
    private static ImString outputFolderField;
    private static ImString bitrateField;
    private static ImString presetName;
    private static int[] startingSequenceNumberField;

    private static boolean[] sceneIncluded = new boolean[0];
    private static String[] sceneNames = new String[0];
    private static boolean showSceneSelection = false;

    private static volatile String pendingOutputFolder = null;

    private static VideoContainer[] supportedContainers = null;
    private static VideoContainer[] supportedContainersWithTransparency = null;

    private BatchExportWindow() {
    }

    public static void open() {
        if (!initialized) {
            settings = BatchExportConfig.load();
            filenamePatternField = ImGuiHelper.createResizableImString(settings.filenamePattern);
            outputFolderField = ImGuiHelper.createResizableImString(settings.outputFolder);
            bitrateField = ImGuiHelper.createResizableImString(settings.bitrateText);
            presetName = ImGuiHelper.createResizableImString("My preset");
            bitrateField.inputData.allowedChars = "0123456789kmb";
            startingSequenceNumberField = new int[]{settings.startingSequenceNumber};
            initialized = true;
        }

        refreshSceneList();
        open = true;
    }

    private static void refreshSceneList() {
        EditorState editorState = EditorStateManager.getCurrent();
        if (editorState == null) {
            sceneIncluded = new boolean[0];
            sceneNames = new String[0];
            return;
        }

        long stamp = editorState.acquireRead();
        try {
            List<EditorScene> scenes = editorState.getScenes(stamp);
            sceneIncluded = new boolean[scenes.size()];
            sceneNames = new String[scenes.size()];
            for (int i = 0; i < scenes.size(); i++) {
                sceneIncluded[i] = true;
                EditorScene scene = scenes.get(i);
                sceneNames[i] = (scene != null && scene.name != null) ? scene.name : ("Scene " + (i + 1));
            }
        } finally {
            editorState.release(stamp);
        }
    }

    public static void render() {
        if (!initialized) {
            // Never opened this session yet, nothing to draw.
            return;
        }

        if (pendingOutputFolder != null) {
            settings.outputFolder = pendingOutputFolder;
            outputFolderField.set(pendingOutputFolder);
            pendingOutputFolder = null;
        }

        if (open) {
            ImGui.openPopup("###FlashbatchBatchExport");
            open = false;
            close = false;
        }

        if (ImGuiHelper.beginPopupModalCloseable(I18n.get("flashback_toolkit.batch_export.title") + "###FlashbatchBatchExport", ImGuiWindowFlags.AlwaysAutoResize)) {
            if (close) {
                close = false;
                ImGui.closeCurrentPopup();
                ImGuiHelper.endPopupModalCloseable();
                return;
            }

            renderPresets();
            renderNamingSection();
            renderExportOptionsSection();
            renderRangeModeSection();
            renderSceneSelectionSection();

            ImGui.dummy(0, 10 * ReplayUI.getUiScale());

            if (ImGui.button(I18n.get("flashback_toolkit.batch_export.confirm"), ImGui.getContentRegionAvailX(), ReplayUI.scaleUi(25))) {
                confirm();
                close = true;
            }

            ImGuiHelper.endPopupModalCloseable();
        }
    }

    private static void renderPresets() {
        ImGuiHelper.separatorWithText("Export presets");
        ImGui.inputText("Preset name", presetName);
        if (ImGui.button("Save preset")) {
            String name = ImGuiHelper.getString(presetName).trim();
            if (!name.isEmpty()) {
                settings.filenamePattern = ImGuiHelper.getString(filenamePatternField);
                settings.outputFolder = ImGuiHelper.getString(outputFolderField);
                settings.bitrateText = ImGuiHelper.getString(bitrateField);
                settings.startingSequenceNumber = startingSequenceNumberField[0];
                ExportPresets.put(name, settings);
            }
        }
        for (String name : java.util.List.copyOf(ExportPresets.all().keySet())) {
            if (ImGui.button("Load##" + name)) {
                settings = ExportPresets.copy(ExportPresets.all().get(name));
                filenamePatternField.set(settings.filenamePattern == null ? "" : settings.filenamePattern);
                outputFolderField.set(settings.outputFolder == null ? "" : settings.outputFolder);
                bitrateField.set(settings.bitrateText == null ? "20m" : settings.bitrateText);
                startingSequenceNumberField[0] = settings.startingSequenceNumber;
            }
            ImGui.sameLine();
            ImGui.text(name);
            ImGui.sameLine();
            if (ImGui.smallButton("Delete##" + name)) ExportPresets.remove(name);
        }
    }

    private static void setResolution(int width, int height) {
        settings.resolution[0] = width;
        settings.resolution[1] = height;
    }

    private static void renderNamingSection() {
        ImGuiHelper.separatorWithText(I18n.get("flashback_toolkit.batch_export.naming"));

        ImGui.setNextItemWidth(ReplayUI.scaleUi(250));
        if (ImGui.inputText(I18n.get("flashback_toolkit.batch_export.filename_pattern"), filenamePatternField)) {
            settings.filenamePattern = ImGuiHelper.getString(filenamePatternField);
        }
        ImGuiHelper.tooltip(I18n.get("flashback_toolkit.batch_export.filename_pattern_tooltip"));

        if (settings.filenamePattern.contains("%seq%")) {
            ImGui.setNextItemWidth(ReplayUI.scaleUi(120));
            if (ImGuiHelper.inputInt(I18n.get("flashback_toolkit.batch_export.starting_sequence"), startingSequenceNumberField)) {
                settings.startingSequenceNumber = startingSequenceNumberField[0];
            }
            ImGuiHelper.tooltip(I18n.get("flashback_toolkit.batch_export.starting_sequence_tooltip"));
        }

        ImGui.textWrapped(I18n.get("flashback_toolkit.batch_export.preview", BatchExportLogic.previewFilename(settings)));

        ImGui.setNextItemWidth(ReplayUI.scaleUi(250));
        if (ImGui.inputText(I18n.get("flashback_toolkit.batch_export.output_folder"), outputFolderField)) {
            settings.outputFolder = ImGuiHelper.getString(outputFolderField);
        }
        ImGui.sameLine();
        if (ImGui.button(I18n.get("flashback_toolkit.batch_export.browse"))) {
            AsyncFileDialogs.openFolderDialog(settings.outputFolder).thenAccept(path -> {
                if (path != null) {
                    pendingOutputFolder = path;
                }
            });
        }
    }

    private static void renderExportOptionsSection() {
        ImGuiHelper.separatorWithText(I18n.get("flashback.capture_options"));

        if (ImGui.button("1080p")) setResolution(1920, 1080);
        ImGui.sameLine();
        if (ImGui.button("1440p")) setResolution(2560, 1440);
        ImGui.sameLine();
        if (ImGui.button("4K")) setResolution(3840, 2160);
        ImGui.sameLine();
        if (ImGui.button("Vertical 1080")) setResolution(1080, 1920);
        ImGui.sameLine();
        if (ImGui.button("Square")) setResolution(1080, 1080);
        ImGui.sameLine();
        if (ImGui.button("Portrait 4:5")) setResolution(1080, 1350);
        ImGuiHelper.inputInt(I18n.get("flashback.resolution"), settings.resolution);
        if (settings.resolution[0] < 16) settings.resolution[0] = 16;
        if (settings.resolution[1] < 16) settings.resolution[1] = 16;
        if (settings.resolution[0] % 2 != 0) settings.resolution[0] += 1;
        if (settings.resolution[1] % 2 != 0) settings.resolution[1] += 1;

        ImGuiHelper.inputFloat(I18n.get("flashback.framerate"), settings.framerate);

        settings.projection = ImGuiHelper.enumCombo(I18n.get("flashback.projection"), settings.projection);
        if (settings.projection == ExportProjection.ORTHOGRAPHIC) {
            ImGui.sliderFloat("Ortho Zoom", settings.orthographicZoom, 0.0f, 10.0f);
        } else if (settings.projection == ExportProjection.CUBE_MAP) {
            int resX = settings.resolution[0];
            int resY = settings.resolution[1];
            if (resX % 4 != 0 || resY % 3 != 0 || resX != resY * 4 / 3) {
                ImGui.text("Warning: Resolution should be 4:3 for cube map export");
            }
        } else if (settings.projection == ExportProjection.EQUIRECTANGULAR) {
            int resX = settings.resolution[0];
            int resY = settings.resolution[1];
            if (resX != resY * 2) {
                ImGui.text("Warning: Resolution should be 2:1 for equirectangular export");
            }
        }

        if (ImGui.checkbox(I18n.get("flashback.reset_rng"), settings.resetRng)) {
            settings.resetRng = !settings.resetRng;
        }
        ImGuiHelper.tooltip(I18n.get("flashback.reset_rng_tooltip"));

        ImGui.sameLine();
        if (ImGui.checkbox(I18n.get("flashback.ssaa"), settings.ssaa)) {
            settings.ssaa = !settings.ssaa;
        }
        ImGuiHelper.tooltip(I18n.get("flashback.ssaa_tooltip"));

        ImGui.sameLine();
        if (ImGui.checkbox(I18n.get("flashback.no_gui"), settings.noGui)) {
            settings.noGui = !settings.noGui;
        }
        ImGuiHelper.tooltip(I18n.get("flashback.no_gui_tooltip"));

        ImGuiHelper.separatorWithText(I18n.get("flashback.video_options"));
        renderVideoOptions();

        AudioCodec[] supportedAudioCodecs = settings.container != null
                ? settings.container.getSupportedAudioCodecs() : new AudioCodec[0];
        if (supportedAudioCodecs.length > 0) {
            ImGuiHelper.separatorWithText(I18n.get("flashback.audio_options"));

            if (ImGui.checkbox(I18n.get("flashback.record_audio"), settings.recordAudio)) {
                settings.recordAudio = !settings.recordAudio;
            }

            if (settings.recordAudio) {
                if (ImGui.checkbox(I18n.get("flashback.stereo_audio"), settings.stereoAudio)) {
                    settings.stereoAudio = !settings.stereoAudio;
                }
                settings.audioCodec = ImGuiHelper.enumCombo(I18n.get("flashback.audio_codec"), settings.audioCodec, supportedAudioCodecs);
            }
        } else {
            settings.recordAudio = false;
        }
    }

    private static void renderVideoOptions() {
        EditorState editorState = EditorStateManager.getCurrent();
        if (editorState != null && !editorState.replayVisuals.renderSky) {
            if (ImGui.checkbox(I18n.get("flashback.transparent_sky"), settings.transparentBackground)) {
                settings.transparentBackground = !settings.transparentBackground;
            }
        } else {
            settings.transparentBackground = false;
        }

        BatchExportLogic.resolveContainerAndCodec(settings);

        VideoContainer[] containers;
        if (settings.transparentBackground) {
            if (supportedContainersWithTransparency == null) {
                supportedContainersWithTransparency = VideoContainer.findSupportedContainers(true);
            }
            containers = supportedContainersWithTransparency;
        } else {
            if (supportedContainers == null) {
                supportedContainers = VideoContainer.findSupportedContainers(false);
            }
            containers = supportedContainers;
        }

        if (containers.length == 0) {
            ImGui.textUnformatted(I18n.get("flashback.no_supported_containers_found"));
            return;
        }

        settings.container = ImGuiHelper.enumCombo(I18n.get("flashback.container"), settings.container, containers);

        if (settings.container == VideoContainer.PNG_SEQUENCE) {
            return;
        }

        VideoCodec[] codecs = settings.container.getSupportedVideoCodecs(settings.transparentBackground);
        if (codecs.length == 0) {
            ImGui.textUnformatted(I18n.get("flashback.no_supported_codecs_found"));
            return;
        }

        if (codecs.length > 1) {
            VideoCodec newCodec = ImGuiHelper.enumCombo(I18n.get("flashback.codec"), settings.videoCodec, codecs);
            if (newCodec != settings.videoCodec) {
                settings.videoCodec = newCodec;
                settings.selectedVideoEncoder = null;
            }
        }

        String[] encoders = settings.videoCodec.getEncoders();
        if (encoders.length > 1) {
            int index = Math.max(0, Arrays.asList(encoders).indexOf(settings.selectedVideoEncoder));
            int[] selected = {index};
            if (ImGuiHelper.combo(I18n.get("flashback.encoder"), selected, encoders)) {
                settings.selectedVideoEncoder = encoders[selected[0]];
            }
        }

        if (settings.videoCodec != VideoCodec.GIF) {
            if (ImGui.checkbox(I18n.get("flashback.use_maximum_bitrate"), settings.useMaximumBitrate)) {
                settings.useMaximumBitrate = !settings.useMaximumBitrate;
            }
            if (!settings.useMaximumBitrate) {
                ImGui.inputText(I18n.get("flashback.bitrate"), bitrateField);
                if (ImGui.isItemDeactivatedAfterEdit()) {
                    settings.bitrateText = ImGuiHelper.getString(bitrateField);
                }
            }
        } else {
            ImGui.pushTextWrapPos();
            ImGui.textColored(0xFFFFFFFF, I18n.get("flashback.gif_output_warning"));
            ImGui.popTextWrapPos();
        }
    }

    private static void renderRangeModeSection() {
        ImGuiHelper.separatorWithText(I18n.get("flashback_toolkit.batch_export.range_mode"));
        ImGui.setNextItemWidth(ReplayUI.scaleUi(220));
        settings.rangeMode = ImGuiHelper.enumCombo(I18n.get("flashback_toolkit.batch_export.range_mode"), settings.rangeMode);
        ImGuiHelper.tooltip(I18n.get("flashback_toolkit.batch_export.range_mode_tooltip"));
    }

    private static void renderSceneSelectionSection() {
        ImGuiHelper.separatorWithText(I18n.get("flashback_toolkit.batch_export.scenes"));

        int includedCount = 0;
        for (boolean included : sceneIncluded) {
            if (included) includedCount++;
        }
        ImGui.textUnformatted(I18n.get("flashback_toolkit.batch_export.scene_count", includedCount, sceneIncluded.length));

        if (ImGui.button(showSceneSelection
                ? I18n.get("flashback_toolkit.batch_export.hide_scenes")
                : I18n.get("flashback_toolkit.batch_export.select_scenes"))) {
            showSceneSelection = !showSceneSelection;
        }

        if (!showSceneSelection) {
            return;
        }

        ImGui.sameLine();
        if (ImGui.button(I18n.get("flashback_toolkit.batch_export.select_all"))) {
            Arrays.fill(sceneIncluded, true);
        }
        ImGui.sameLine();
        if (ImGui.button(I18n.get("flashback_toolkit.batch_export.select_none"))) {
            Arrays.fill(sceneIncluded, false);
        }

        if (ImGui.beginChild("###FlashbatchSceneList", 0, ReplayUI.scaleUi(120), true)) {
            for (int i = 0; i < sceneIncluded.length; i++) {
                if (ImGui.checkbox(sceneNames[i] + "##scene" + i, sceneIncluded[i])) {
                    sceneIncluded[i] = !sceneIncluded[i];
                }
            }
            ImGui.endChild();
        }
    }

    private static void confirm() {
        settings.filenamePattern = ImGuiHelper.getString(filenamePatternField);
        settings.outputFolder = ImGuiHelper.getString(outputFolderField);
        settings.bitrateText = ImGuiHelper.getString(bitrateField);

        BatchExportConfig.save(settings);
        BatchExportLogic.queueScenes(settings, sceneIncluded);
    }
}
