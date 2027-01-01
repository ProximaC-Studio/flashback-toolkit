package studio.proximac.flashbacktoolkit.batch;

import com.moulberry.flashback.combo_options.VideoCodec;
import com.moulberry.flashback.combo_options.VideoContainer;

import java.util.List;

/** Starting points for common formats. Bitrates are editable after applying. */
public final class QuickExportProfiles {
    public record Profile(String name, int width, int height, float fps, String bitrate) {
        public void apply(BatchExportSettings settings) {
            settings.resolution = new int[]{width, height};
            settings.framerate = new float[]{fps};
            settings.container = VideoContainer.MP4;
            settings.videoCodec = VideoCodec.H264;
            settings.selectedVideoEncoder = null;
            settings.transparentBackground = false;
            settings.useMaximumBitrate = false;
            settings.bitrateText = bitrate;
        }
    }

    private static final List<Profile> PROFILES = List.of(
            new Profile("YouTube 1080p", 1920, 1080, 60, "20m"),
            new Profile("YouTube 1440p", 2560, 1440, 60, "32m"),
            new Profile("YouTube Shorts", 1080, 1920, 60, "20m"),
            new Profile("Instagram Reels", 1080, 1920, 30, "12m"),
            new Profile("Square video", 1080, 1080, 30, "12m")
    );

    private QuickExportProfiles() {}

    public static List<Profile> all() { return PROFILES; }
}
