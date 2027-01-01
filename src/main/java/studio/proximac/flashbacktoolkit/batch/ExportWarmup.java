package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.AudioCodec;
import com.moulberry.flashback.combo_options.VideoCodec;
import com.moulberry.flashback.combo_options.VideoContainer;
import com.moulberry.flashback.state.EditorStateManager;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.util.concurrent.CompletableFuture;

/** Preloads FFmpeg after a replay opens, then fills Flashback's codec caches on the client thread. */
public final class ExportWarmup {
    private static CompletableFuture<Boolean> nativeReady;
    private static int stage;
    private static boolean done;

    private ExportWarmup() {}

    public static void tick() {
        if (done || Flashback.isExporting() || Flashback.getReplayServer() == null
                || EditorStateManager.getCurrent() == null) return;
        if (nativeReady == null) {
            nativeReady = CompletableFuture.supplyAsync(() -> {
                try {
                    // JavaCPP loads native libraries here. No Minecraft or Flashback UI state is touched.
                    Class.forName("org.bytedeco.ffmpeg.global.avcodec", true, ExportWarmup.class.getClassLoader());
                    Class.forName("org.bytedeco.ffmpeg.global.avformat", true, ExportWarmup.class.getClassLoader());
                    return true;
                } catch (ClassNotFoundException | LinkageError | RuntimeException error) {
                    ToolkitClient.LOGGER.warn("Could not preload FFmpeg; normal export initialization remains available", error);
                    return false;
                }
            }, task -> {
                Thread thread = new Thread(task, "Flashback Toolkit FFmpeg preload");
                thread.setDaemon(true);
                thread.start();
            });
            return;
        }
        if (!nativeReady.isDone()) return;
        if (!nativeReady.join()) { done = true; return; }
        try {
            // Flashback's enum caches are mutable. Populate them on the client thread,
            // one codec or container per tick, so the export UI can use them safely.
            VideoCodec[] video = VideoCodec.values();
            AudioCodec[] audio = AudioCodec.values();
            VideoContainer[] containers = VideoContainer.values();
            if (stage < video.length) {
                video[stage++].getEncoders();
            } else if (stage < video.length + audio.length) {
                audio[stage++ - video.length].getEncoders();
            } else if (stage < video.length + audio.length + containers.length * 3) {
                int index = stage++ - video.length - audio.length;
                var container = containers[index / 3];
                switch (index % 3) {
                    case 0 -> container.getSupportedVideoCodecs(false);
                    case 1 -> container.getSupportedVideoCodecs(true);
                    case 2 -> container.getSupportedAudioCodecs();
                }
            } else {
                // Initialize the native export window's static UI fields on the client thread.
                Class.forName("com.moulberry.flashback.editor.ui.windows.StartExportWindow",
                        true, ExportWarmup.class.getClassLoader());
                done = true;
            }
        } catch (ClassNotFoundException | LinkageError | RuntimeException error) {
            done = true;
            ToolkitClient.LOGGER.warn("Export cache preload failed; normal initialization remains available", error);
        }
    }
}
