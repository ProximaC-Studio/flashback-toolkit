package studio.proximac.flashbacktoolkit.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** Finds a dry, supported two-block space in recorded terrain. */
final class SpawnSelector {
    private SpawnSelector() {}

    static BlockPos candidate(ServerLevel level, LevelChunk chunk, double targetX, double targetZ) {
        BlockPos best = null;
        double distance = Double.POSITIVE_INFINITY;
        // Search all columns, starting at the surface. Avoid consulting adjacent chunks.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 1;
            if (y <= level.getMinY() || y + 1 >= level.getMaxY()) continue;
            var feet = chunk.getPos().getBlockAt(x, y, z);
            var floor = feet.below();
            var state = level.getBlockState(floor);
            if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()
                    || !state.getFluidState().isEmpty() || !state.isFaceSturdy(level, floor, Direction.UP)
                    || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.CACTUS)
                    || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                    || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SWEET_BERRY_BUSH)
                    || state.is(Blocks.WITHER_ROSE) || state.is(Blocks.POINTED_DRIPSTONE)) continue;
            double dx = feet.getX() + 0.5 - targetX, dz = feet.getZ() + 0.5 - targetZ;
            double d = dx * dx + dz * dz;
            if (d < distance) { best = feet; distance = d; }
        }
        return best;
    }

    static double distance(BlockPos pos, double x, double z) {
        double dx = pos.getX() + 0.5 - x, dz = pos.getZ() + 0.5 - z;
        return dx * dx + dz * dz;
    }
}
