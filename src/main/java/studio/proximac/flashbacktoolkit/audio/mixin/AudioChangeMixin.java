package studio.proximac.flashbacktoolkit.audio.mixin;

import com.moulberry.flashback.keyframe.change.KeyframeChangePlayAudio;
import com.moulberry.flashback.keyframe.handler.KeyframeHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.audio.AudioChangeAccess;
import studio.proximac.flashbacktoolkit.audio.AudioChannels;

import java.util.Set;

@Mixin(value = KeyframeChangePlayAudio.class, remap = false)
public class AudioChangeMixin implements AudioChangeAccess {
    @Unique private float toolkit$gain = 1;
    @Unique private Set<Object> toolkit$previousClaims;

    @Override public void toolkit$setGain(float gain) { toolkit$gain = gain; }

    @Inject(method = "apply", at = @At("HEAD"))
    private void toolkit$beforeApply(KeyframeHandler handler, CallbackInfo ci) {
        toolkit$previousClaims = AudioChannels.claimed();
    }

    @Inject(method = "apply", at = @At("RETURN"))
    private void toolkit$afterApply(KeyframeHandler handler, CallbackInfo ci) {
        AudioChannels.applyGainToNewClaims(toolkit$previousClaims, toolkit$gain);
        toolkit$previousClaims = null;
    }
}
