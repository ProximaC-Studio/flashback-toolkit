package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.combo_options.AudioCodec;
import com.moulberry.flashback.combo_options.ExportProjection;
import com.moulberry.flashback.combo_options.VideoCodec;
import com.moulberry.flashback.combo_options.VideoContainer;
import com.moulberry.flashback.configuration.FlashbackConfigV1;

/**
 * Export parameters used by {@link BatchExportWindow}. Kept entirely separate
 * from Flashback's own {@link FlashbackConfigV1}: editing or saving these
 * never touches Flashback's Preferences, they only travel with the jobs this
 * mod queues.
 */
public class BatchExportSettings {

    public String filenamePattern = "%scene%";
    public String outputFolder = "";
    public RangeMode rangeMode = RangeMode.IN_OUT;

    /**
     * Value that Flashback's shared, session-wide %seq% counter is reset to
     * right before this batch queues its first scene. Only shown/relevant
     * when the filename pattern actually contains %seq%.
     */
    public int startingSequenceNumber = 1;

    public int[] resolution = {1920, 1080};
    public float[] framerate = {60.0f};
    public ExportProjection projection = ExportProjection.PERSPECTIVE;
    public float[] orthographicZoom = {1.0f};
    public boolean resetRng = false;
    public boolean ssaa = false;
    public boolean noGui = false;

    public VideoContainer container = null;
    public VideoCodec videoCodec = null;
    public int[] selectedVideoEncoder = {0};
    public boolean useMaximumBitrate = true;
    public String bitrateText = "20m";

    public boolean transparentBackground = false;

    public boolean recordAudio = true;
    public boolean stereoAudio = true;
    public AudioCodec audioCodec = AudioCodec.AAC;

    /**
     * Seeds sensible defaults from Flashback's current export preferences.
     * Only used the very first time the batch export window is opened, before
     * any batch-specific settings have ever been saved to disk.
     */
    static BatchExportSettings seedFromFlashbackDefaults() {
        BatchExportSettings settings = new BatchExportSettings();

        FlashbackConfigV1 config = Flashback.getConfig();
        config.forceDefaultExportSettings.apply(config.internalExport);

        settings.outputFolder = config.internalExport.defaultExportPath != null
                ? config.internalExport.defaultExportPath : "";

        if (config.internalExport.resolution != null && config.internalExport.resolution.length == 2) {
            settings.resolution = config.internalExport.resolution.clone();
        }
        if (config.internalExport.framerate != null && config.internalExport.framerate.length == 1) {
            settings.framerate = config.internalExport.framerate.clone();
        }
        if (config.internalExport.projection != null) {
            settings.projection = config.internalExport.projection;
        }
        if (config.internalExport.orthographicZoom != null && config.internalExport.orthographicZoom.length == 1) {
            settings.orthographicZoom = config.internalExport.orthographicZoom.clone();
        }
        settings.resetRng = config.internalExport.resetRng;
        settings.ssaa = config.internalExport.ssaa;
        settings.noGui = config.internalExport.noGui;
        settings.container = config.internalExport.container;
        settings.videoCodec = config.internalExport.videoCodec;
        if (config.internalExport.selectedVideoEncoder != null && config.internalExport.selectedVideoEncoder.length == 1) {
            settings.selectedVideoEncoder = config.internalExport.selectedVideoEncoder.clone();
        }
        settings.useMaximumBitrate = config.internalExport.useMaximumBitrate;
        settings.transparentBackground = config.internalExport.transparentBackground;
        settings.recordAudio = config.internalExport.recordAudio;
        settings.stereoAudio = config.internalExport.stereoAudio;
        settings.audioCodec = config.internalExport.audioCodec != null ? config.internalExport.audioCodec : AudioCodec.AAC;

        return settings;
    }
}
