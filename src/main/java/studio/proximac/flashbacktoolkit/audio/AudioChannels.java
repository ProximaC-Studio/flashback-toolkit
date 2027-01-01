package studio.proximac.flashbacktoolkit.audio;

import studio.proximac.flashbacktoolkit.audio.mixin.AudioManagerAccessor;
import studio.proximac.flashbacktoolkit.audio.mixin.PlayingAudioAccessor;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class AudioChannels {
    private AudioChannels() {}

    public static Set<Object> claimed() {
        Set<Object> result = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Object instance : AudioManagerAccessor.toolkit$getInstances()) {
            if (((PlayingAudioAccessor) instance).toolkit$isClaimed()) result.add(instance);
        }
        return result;
    }

    public static void applyGainToNewClaims(Set<Object> previous, float gain) {
        for (Object instance : AudioManagerAccessor.toolkit$getInstances()) {
            var access = (PlayingAudioAccessor) instance;
            if (access.toolkit$isClaimed() && !previous.contains(instance)) {
                var channel = access.toolkit$getChannel();
                if (channel != null) channel.execute(c -> c.setVolume(gain));
                return;
            }
        }
    }
}
