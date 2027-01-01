package studio.proximac.flashbacktoolkit.world.mixin;

import com.moulberry.flashback.playback.ReplayGamePacketHandler;
import com.moulberry.flashback.playback.ReplayServer;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.world.WorldScan;

@Mixin(value = ReplayServer.class, remap = false)
public abstract class ReplayScanMixin {
    @Shadow private int currentTick;
    @Shadow @Final private ReplayGamePacketHandler gamePacketHandler;

    @Inject(method = "handleNextTick", at = @At("HEAD"))
    private void toolkit$flushChunks(CallbackInfo ci) {
        WorldScan.beforeNextTick((ReplayServer) (Object) this);
    }

    @Inject(method = "handleActions", at = @At("TAIL"))
    private void toolkit$advanceScan(CallbackInfo ci) {
        WorldScan.actionsComplete((ReplayServer) (Object) this, currentTick);
    }

    // Cached packets can be skipped by Flashback when the same chunk is already loaded.
    @Redirect(method = "handleLevelChunkCached", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundLevelChunkWithLightPacket;getX()I", remap = true))
    private int toolkit$cachedChunk(ClientboundLevelChunkWithLightPacket packet) {
        WorldScan.mark(gamePacketHandler.level(), ChunkPos.asLong(packet.getX(), packet.getZ()), true);
        return packet.getX();
    }
}
