package studio.proximac.flashbacktoolkit.world.mixin;

import com.moulberry.flashback.playback.ReplayGamePacketHandler;
import com.moulberry.flashback.playback.ReplayServer;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.ChunkPos;
import java.util.function.BooleanSupplier;
import org.objectweb.asm.Opcodes;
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
    @Shadow private boolean isFrozen;
    @Shadow @Final private ReplayGamePacketHandler gamePacketHandler;

    @Inject(method = "handleNextTick", at = @At("HEAD"))
    private void toolkit$flushChunks(CallbackInfo ci) {
        WorldScan.beforeNextTick((ReplayServer) (Object) this);
    }

    // runUpdates also returns when handleActions has no work. The writer may
    // finish while Flashback is already at the requested tick.
    @Inject(method = "runUpdates", at = @At("RETURN"))
    private void toolkit$advanceScan(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        WorldScan.actionsComplete((ReplayServer) (Object) this, currentTick);
    }

    // A freeze keyframe must not prevent processing recorded packets for a scan.
    // Leave Flashback's normal freeze behavior untouched outside the scan.
    @Redirect(method = "runUpdates", at = @At(value = "FIELD",
            target = "Lcom/moulberry/flashback/playback/ReplayServer;isFrozen:Z",
            opcode = Opcodes.GETFIELD, ordinal = 1))
    private boolean toolkit$processFrozenSeek(ReplayServer server) {
        return !WorldScan.isScanning(server) && isFrozen;
    }

    // Cached packets can be skipped by Flashback when the same chunk is already loaded.
    @Redirect(method = "handleLevelChunkCached", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ClientboundLevelChunkWithLightPacket;getX()I", remap = true))
    private int toolkit$cachedChunk(ClientboundLevelChunkWithLightPacket packet) {
        WorldScan.mark(gamePacketHandler.level(), ChunkPos.asLong(packet.getX(), packet.getZ()), true);
        return packet.getX();
    }
}
