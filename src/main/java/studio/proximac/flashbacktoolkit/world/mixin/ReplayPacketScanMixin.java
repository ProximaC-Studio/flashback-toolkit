package studio.proximac.flashbacktoolkit.world.mixin;

import com.moulberry.flashback.playback.ReplayGamePacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import studio.proximac.flashbacktoolkit.world.WorldScan;

@Mixin(value = ReplayGamePacketHandler.class, remap = false)
public abstract class ReplayPacketScanMixin {
    @Shadow public abstract ServerLevel level();

    @Inject(method = {"handleLevelChunkWithLight", "method_11128"}, at = @At("TAIL"))
    private void toolkit$chunk(ClientboundLevelChunkWithLightPacket packet, CallbackInfo ci) {
        WorldScan.mark(level(), ChunkPos.asLong(packet.getX(), packet.getZ()), true);
    }

    @Inject(method = "setBlockState", at = @At("TAIL"))
    private void toolkit$block(ServerLevel level, BlockPos pos, BlockState state, CallbackInfo ci) {
        WorldScan.mark(level, ChunkPos.asLong(pos), false);
    }

    @Inject(method = {"handleBlockEntityData", "method_11094"}, at = @At("TAIL"))
    private void toolkit$blockEntity(ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        WorldScan.mark(level(), ChunkPos.asLong(packet.getPos()), false);
    }
}
