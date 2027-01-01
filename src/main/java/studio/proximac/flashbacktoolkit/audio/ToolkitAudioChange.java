package studio.proximac.flashbacktoolkit.audio;

import com.moulberry.flashback.keyframe.change.KeyframeChangePlayAudio;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import com.moulberry.flashback.sound.FlashbackAudioBuffer;

public final class ToolkitAudioChange extends KeyframeChangePlayAudio {
    private final float gain;

    public ToolkitAudioChange(FlashbackAudioBuffer buffer, int tick, float sourceSeconds, float gain) {
        super(buffer, tick, sourceSeconds);
        this.gain = gain;
    }

    @Override
    public void apply(KeyframeHandler handler) {
        var before = AudioChannels.claimed();
        super.apply(handler);
        AudioChannels.applyGainToNewClaims(before, gain);
    }
}
