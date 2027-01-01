package studio.proximac.flashbacktoolkit.audio.mixin;

import net.minecraft.client.sounds.ChannelAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.moulberry.flashback.sound.FlashbackAudioManager$PlayingAudioInstance", remap = false)
public interface PlayingAudioAccessor {
    @Accessor("claimed") boolean toolkit$isClaimed();
    @Accessor("channelHandle") ChannelAccess.ChannelHandle toolkit$getChannel();
}
