package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.Utils;
import com.moulberry.flashback.combo_options.AudioCodec;
import com.moulberry.flashback.combo_options.VideoCodec;
import com.moulberry.flashback.combo_options.VideoContainer;
import com.moulberry.flashback.editor.ui.windows.ExportQueueWindow;
import com.moulberry.flashback.exporting.ExportJobQueue;
import com.moulberry.flashback.exporting.ExportSettings;
import com.moulberry.flashback.playback.ReplayServer;
import com.moulberry.flashback.state.EditorScene;
import com.moulberry.flashback.state.EditorState;
import com.moulberry.flashback.state.EditorStateManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.FileUtil;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Core logic for "Flashback Batch Export".
 * <p>
 * Iterates over every scene of the currently open replay project (or a
 * user-picked subset of them) and pushes one export job per scene into
 * Flashback's own render queue ({@link ExportJobQueue}), using the
 * {@link BatchExportSettings} configured in {@link BatchExportWindow} rather
 * than Flashback's own Preferences/export defaults.
 * <p>
 * Nothing is rendered automatically: jobs are only queued. The user still has
 * to open the queue window and press "render" themselves, exactly as if they
 * had added each scene one by one with Flashback's own "Add to Queue" button.
 */
public final class BatchExportLogic {

    private static final Logger LOGGER = LoggerFactory.getLogger("FlashbackToolkit");

    private BatchExportLogic() {
    }

    /**
     * Queues one export job per included scene of the currently open replay
     * project, using {@code settings} for every encoding/naming/range option.
     *
     * @param settings      the batch export parameters to use for every job
     * @param includeScene  per-scene inclusion mask (same indices as the
     *                      project's scene list); {@code null} means "include
     *                      every scene"
     * @return the number of scenes that were queued, 0 if none were included
     *         or the project has no scenes, or -1 if there is no replay
     *         project currently open (or no local player available yet)
     */
    public static int queueScenes(BatchExportSettings settings, boolean[] includeScene) {
        EditorState editorState = EditorStateManager.getCurrent();
        if (editorState == null) {
            LOGGER.warn("[FlashbackToolkit] No editor state open, nothing to export.");
            return -1;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            LOGGER.warn("[FlashbackToolkit] No local player available, nothing to export.");
            return -1;
        }

        resolveContainerAndCodec(settings);
        if (settings.container == null) {
            LOGGER.warn("[FlashbackToolkit] No supported video container found, aborting.");
            return -1;
        }

        ReplayServer replayServer = Flashback.getReplayServer();
        int totalTicks = replayServer != null ? replayServer.getTotalReplayTicks() : 0;

        // Same camera anchor Flashback itself uses for a manual export: the
        // player's current position/rotation at the moment of the click.
        Vec3 cameraPosition = player.position();
        float cameraYaw = player.getYRot();
        float cameraPitch = player.getXRot();

        boolean transparent = settings.transparentBackground && !editorState.replayVisuals.renderSky;

        VideoCodec useVideoCodec = settings.videoCodec;
        String encoder;
        boolean shouldRecordAudio = settings.recordAudio;
        AudioCodec useAudioCodec = settings.audioCodec;

        if (settings.container == VideoContainer.PNG_SEQUENCE) {
            useVideoCodec = null;
            encoder = null;
            shouldRecordAudio = false;
        } else if (useVideoCodec != null && settings.selectedVideoEncoder != null
                && settings.selectedVideoEncoder.length == 1) {
            String[] encoders = useVideoCodec.getEncoders();
            int index = settings.selectedVideoEncoder[0];
            encoder = (index >= 0 && index < encoders.length) ? encoders[index] : encoders[0];
        } else {
            encoder = null;
        }
        if (!shouldRecordAudio) {
            useAudioCodec = null;
        }

        int numBitrate = settings.useMaximumBitrate ? 0 : parseBitrate(settings.bitrateText);
        String extension = settings.container.extension();
        Path folder = resolveOutputFolder(settings.outputFolder);

        // Flashback's %seq% is a single counter shared with its own manual
        // export window, and it is never reset when the render queue is
        // cleared. Force it to the user-chosen starting point so this batch's
        // first queued scene resolves %seq% to exactly that value.
        if (settings.filenamePattern.contains("%seq%")) {
            Utils.exportSequenceCount = settings.startingSequenceNumber;
        }

        // Snapshot the scene list once under a read lock, just to know how many
        // scenes there are and what the currently active one is (so we can
        // restore it afterwards).
        int sceneCount;
        int originalSceneIndex;
        long readStamp = editorState.acquireRead();
        try {
            List<EditorScene> scenes = editorState.getScenes(readStamp);
            sceneCount = scenes.size();
            originalSceneIndex = editorState.getSceneIndex();
        } finally {
            editorState.release(readStamp);
        }

        if (sceneCount == 0) {
            return 0;
        }

        int queuedCount = 0;

        for (int i = 0; i < sceneCount; i++) {
            if (includeScene != null && i < includeScene.length && !includeScene[i]) {
                continue;
            }

            String sceneName;

            // Switch the active scene to #i. This is what makes Flashback's own
            // %scene% template variable (Utils.resolveFilenameTemplate) resolve
            // against scene #i instead of whichever scene the user had selected
            // in the editor.
            long writeStamp = editorState.acquireWrite();
            try {
                editorState.setSceneIndex(i, writeStamp);
                EditorScene scene = editorState.getCurrentScene(writeStamp);
                sceneName = (scene != null && scene.name != null) ? scene.name : ("Scene " + (i + 1));
            } finally {
                editorState.release(writeStamp);
            }

            EditorState.StartAndEnd range = computeRange(settings.rangeMode, editorState, replayServer);
            int start = range.start();
            int end = range.end();

            if (replayServer != null) {
                start = Math.min(start, totalTicks);
                end = Math.min(end, totalTicks);
            }

            // Deep-copy the WHOLE project only after switching the scene index,
            // so this particular job's copy will render scene #i when it is
            // eventually processed by the render queue.
            EditorState snapshotForJob = editorState.copy();

            String defaultName = resolveFilename(settings.filenamePattern, extension, folder);
            Utils.exportSequenceCount++;

            Path outputPath = folder.resolve(defaultName);

            ExportSettings exportSettings = new ExportSettings(
                    defaultName,
                    snapshotForJob,
                    cameraPosition,
                    cameraYaw,
                    cameraPitch,
                    settings.resolution[0],
                    settings.resolution[1],
                    start,
                    end,
                    settings.projection,
                    settings.orthographicZoom[0],
                    Math.max(1.0f, settings.framerate[0]),
                    settings.resetRng,
                    settings.container,
                    useVideoCodec,
                    encoder,
                    numBitrate,
                    transparent,
                    settings.ssaa,
                    settings.noGui,
                    shouldRecordAudio,
                    settings.stereoAudio,
                    useAudioCodec,
                    outputPath,
                    "%04d"
            );

            ExportJobQueue.queuedJobs.add(exportSettings);
            queuedCount++;
            LOGGER.info("[FlashbackToolkit] Queued scene '{}' -> {}", sceneName, outputPath);
        }

        // Restore whichever scene was active before we started, so the editor
        // doesn't appear to have silently jumped to the last scene.
        long restoreStamp = editorState.acquireWrite();
        try {
            editorState.setSceneIndex(originalSceneIndex, restoreStamp);
        } finally {
            editorState.release(restoreStamp);
        }

        if (queuedCount > 0) {
            ExportQueueWindow.open();
        }

        return queuedCount;
    }

    /**
     * Resolves the time range for one scene according to {@code mode}, falling
     * back through the same chain Flashback's own manual export button uses
     * (keyframes, then whole replay) whenever the requested source is empty or
     * degenerate for that particular scene.
     */
    private static EditorState.StartAndEnd computeRange(RangeMode mode, EditorState editorState, ReplayServer replayServer) {
        EditorState.StartAndEnd primary = switch (mode) {
            case IN_OUT -> editorState.getExportStartAndEnd();
            case KEYFRAMES -> editorState.getFirstAndLastTicksInTracks();
            case FOOTAGE -> new EditorState.StartAndEnd(0, replayServer != null ? replayServer.getTotalReplayTicks() : -1);
        };

        int start = primary.start();
        int end = primary.end();

        if (start < 0 || end < 0 || start == end) {
            EditorState.StartAndEnd firstAndLast = editorState.getFirstAndLastTicksInTracks();
            start = firstAndLast.start();
            end = firstAndLast.end();
            if (start < 0) {
                start = 0;
            }
            if (end < 0 || start == end) {
                end = replayServer != null ? replayServer.getTotalReplayTicks() : (start + 100);
            }
        }

        start = Math.max(0, start);
        end = Math.max(start, end);
        return new EditorState.StartAndEnd(start, end);
    }

    /**
     * Mirrors the defaulting logic Flashback's own StartExportWindow performs:
     * picks a supported container/codec whenever the configured one is null or
     * no longer valid for the current transparency setting.
     */
    static void resolveContainerAndCodec(BatchExportSettings settings) {
        if (settings.container == null || !isSupportedContainer(settings.container, settings.transparentBackground)) {
            VideoContainer[] containers = VideoContainer.findSupportedContainers(settings.transparentBackground);
            settings.container = containers.length > 0 ? containers[0] : null;
        }

        if (settings.container != null && settings.container != VideoContainer.PNG_SEQUENCE) {
            VideoCodec[] codecs = settings.container.getSupportedVideoCodecs(settings.transparentBackground);
            if (codecs.length > 0 && (settings.videoCodec == null || !Arrays.asList(codecs).contains(settings.videoCodec))) {
                settings.videoCodec = codecs[0];
            }
        }
    }

    private static boolean isSupportedContainer(VideoContainer container, boolean transparent) {
        for (VideoContainer supported : VideoContainer.findSupportedContainers(transparent)) {
            if (supported == container) {
                return true;
            }
        }
        return false;
    }

    private static Path resolveOutputFolder(String folderStr) {
        try {
            if (folderStr != null && !folderStr.isBlank() && Files.isDirectory(Path.of(folderStr))) {
                return Path.of(folderStr);
            }
        } catch (Exception ignored) {
        }

        try {
            String configPath = Flashback.getConfig().internalExport.defaultExportPath;
            if (configPath != null && !configPath.isBlank() && Files.isDirectory(Path.of(configPath))) {
                return Path.of(configPath);
            }
        } catch (Exception ignored) {
        }

        return FabricLoader.getInstance().getGameDir();
    }

    private static String resolveFilename(String pattern, String extension, Path folder) {
        String desiredName = Utils.resolveFilenameTemplate(pattern);
        try {
            return FileUtil.findAvailableName(folder, desiredName, "." + extension);
        } catch (Exception e) {
            return desiredName + "." + extension;
        }
    }

    /**
     * Resolves what the next scene's filename would look like, without
     * touching the filesystem or the shared export sequence counter. Used by
     * {@link BatchExportWindow} for a live preview.
     */
    static String previewFilename(BatchExportSettings settings) {
        String extension = settings.container != null ? settings.container.extension() : "mp4";
        return Utils.resolveFilenameTemplate(settings.filenamePattern) + "." + extension;
    }

    private static int parseBitrate(String text) {
        if (text == null) {
            return 0;
        }

        int number = 0;
        int modifier = 1;
        int total = 0;

        for (char c : text.toCharArray()) {
            if (c >= '0' && c <= '9') {
                if (modifier > 1) {
                    total += number * modifier;
                    number = 0;
                    modifier = 1;
                }
                number *= 10;
                number += c - '0';
            } else if (c == 'k') {
                modifier *= 1_000;
            } else if (c == 'm') {
                modifier *= 1_000_000;
            } else if (c == 'b') {
                modifier *= 1_000_000_000;
            }
        }

        total += number * modifier;
        return total;
    }
}
