package studio.proximac.flashbacktoolkit.audio.mixin;

import com.moulberry.flashback.sound.FlashbackAudioManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

@Mixin(value = FlashbackAudioManager.class, remap = false)
public interface AudioManagerAccessor {
    @Accessor("instances")
    static List<?> toolkit$getInstances() { throw new AssertionError(); }
}
