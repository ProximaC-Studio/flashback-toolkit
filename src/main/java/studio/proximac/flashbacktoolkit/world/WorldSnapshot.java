package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.ext.ServerLevelExt;
import com.moulberry.flashback.playback.ReplayServer;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.PrimaryLevelData;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/** Captures only the reconstructed, currently available overworld chunks on the replay server thread. */
final class WorldSnapshot {
    static final int MAX_CHUNKS = 2048;
    record Chunk(ChunkPos position, CompoundTag data) {}
    record Snapshot(CompoundTag levelData, List<Chunk> chunks, int tick) {}

    private WorldSnapshot() {}

    static Snapshot capture(ReplayServer replay, ResourceKey<Level> dimension, String name, WorldTerrain terrain) throws ReflectiveOperationException {
        if (Flashback.getReplayServer() != replay || !replay.replayPaused || Flashback.isExporting()) {
            throw new IllegalStateException("Pause the replay and stop any video export first.");
        }
        ServerLevel level = replay.getLevel(dimension);
        if (level == null) throw new IllegalStateException("The viewed replay dimension is unavailable: " + dimension.identifier());
        var dimensions = WorldPresets.createNormalWorldDimensions(replay.registryAccess());
        var overworldType = dimensions.get(LevelStem.OVERWORLD).orElseThrow().type().value();
        if (level.getMinY() != overworldType.minY() || level.getHeight() != overworldType.height()) {
            throw new IllegalStateException("This dimension has a different height range from the vanilla overworld.");
        }

        // Flashback 0.39.10 marks received chunks in this @Unique ServerLevel field.
        // Fail closed if its implementation changes instead of exporting generated terrain.
        Field field = ServerLevel.class.getDeclaredField("validChunks");
        field.setAccessible(true);
        if (!(field.get(level) instanceof LongSet valid)) {
            throw new IllegalStateException("Flashback's recorded chunk index is unavailable.");
        }
        if (valid.size() > MAX_CHUNKS) {
            throw new IllegalStateException("This snapshot exceeds the 2,048 chunk safety limit.");
        }
        long[] positions = valid.toLongArray();
        List<Chunk> chunks = new ArrayList<>();
        ChunkPos spawn = null;
        int spawnY = 0;
        double bestDistance = Double.POSITIVE_INFINITY;
        var viewers = replay.getReplayViewers().iterator();
        var viewer = viewers.hasNext() ? viewers.next() : null;
        double targetX = viewer == null ? 0 : viewer.getX();
        double targetZ = viewer == null ? 0 : viewer.getZ();
        for (long position : positions) {
            if (!((ServerLevelExt) level).flashback$shouldSendChunk(position)) continue;
            ChunkPos pos = new ChunkPos(position);
            // Flashback itself retrieves received chunks through ServerLevel.getChunk.
            // getChunkNow can miss chunks in the replay server's chunk cache.
            var chunk = level.getChunk(pos.x, pos.z);
            CompoundTag data = SerializableChunkData.copyOf(level, chunk).write();
            chunks.add(new Chunk(pos, data));
            double dx = pos.getMiddleBlockX() - targetX;
            double dz = pos.getMiddleBlockZ() - targetZ;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                spawn = pos;
                spawnY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, 8, 8) + 1;
            }
        }
        if (spawn == null) throw new IllegalStateException("No recorded chunks available in " + dimension.identifier()
                + " at this tick. Seek to a point with visible terrain.");

        var registry = replay.registryAccess();
        var config = WorldDataConfiguration.DEFAULT;
        var settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                new GameRules(config.enabledFeatures()), config);
        var options = new WorldOptions(0L, true, false);
        var selectedDimensions = terrain.dimensions(registry, dimensions);
        var worldGen = WorldGenSettings.encode(registry.createSerializationContext(NbtOps.INSTANCE), options, selectedDimensions)
                .getOrThrow();
        var data = new PrimaryLevelData(settings, options, terrain.specialProperty(), Lifecycle.stable());
        data.setSpawn(LevelData.RespawnData.of(Level.OVERWORLD,
                new BlockPos(spawn.getMiddleBlockX(), spawnY, spawn.getMiddleBlockZ()), 0, 0));
        data.setGameTime(level.getGameTime());
        data.setDayTime(level.getDayTime());
        CompoundTag tag = data.createTag(registry, null);
        // Replay worlds use Flashback's empty generator. Replace it with vanilla world generation.
        tag.put("WorldGenSettings", worldGen);
        return new Snapshot(tag, List.copyOf(chunks), replay.getReplayTick());
    }
}
