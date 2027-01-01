package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.ext.ServerLevelExt;
import com.moulberry.flashback.playback.ReplayServer;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.PrimaryLevelData;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class WorldSnapshot {
    static final int MAX_CHUNKS = 2048;
    record Chunk(ChunkPos position, CompoundTag data) {}
    record Snapshot(CompoundTag levelData, List<Chunk> chunks, Map<ChunkPos, CompoundTag> entities, int tick) {}
    record Settings(String name, WorldTerrain terrain, WorldRuleValues rules, Difficulty difficulty, WorldOptions options,
                    long gameTime, long dayTime, boolean raining, boolean thundering) {}

    private WorldSnapshot() {}

    static Settings settings(ServerLevel level, String name, WorldTerrain terrain, WorldRuleValues rules,
                             Difficulty difficulty, WorldOptions options) {
        return new Settings(name, terrain, rules, difficulty, options, level.getGameTime(), level.getDayTime(),
                level.isRaining(), level.isThundering());
    }

    static void check(ReplayServer replay) {
        if (Flashback.getReplayServer() != replay || !replay.replayPaused || Flashback.isExporting())
            throw new IllegalStateException("Pause the replay and stop any video export first.");
    }

    static void checkDimension(ReplayServer replay, ServerLevel level) {
        var dimensions = WorldPresets.createNormalWorldDimensions(replay.registryAccess());
        var type = dimensions.get(LevelStem.OVERWORLD).orElseThrow().type().value();
        if (level.getMinY() != type.minY() || level.getHeight() != type.height())
            throw new IllegalStateException("This dimension has a different height range from the vanilla overworld.");
    }

    static double[] target(ReplayServer replay) {
        var viewers = replay.getReplayViewers().iterator();
        var viewer = viewers.hasNext() ? viewers.next() : null;
        return new double[]{viewer == null ? 0 : viewer.getX(), viewer == null ? 0 : viewer.getZ()};
    }

    static Snapshot capture(ReplayServer replay, ResourceKey<Level> dimension, String name, WorldTerrain terrain,
                            WorldRuleValues rules, Difficulty difficulty, WorldOptions options) throws ReflectiveOperationException {
        check(replay);
        ServerLevel level = replay.getLevel(dimension);
        if (level == null) throw new IllegalStateException("The viewed dimension is unavailable.");
        checkDimension(replay, level);
        Field field = ServerLevel.class.getDeclaredField("validChunks");
        field.setAccessible(true);
        if (!(field.get(level) instanceof LongSet valid)) throw new IllegalStateException("Recorded chunk index unavailable.");
        if (valid.size() > MAX_CHUNKS) throw new IllegalStateException("Snapshot exceeds 2,048 chunks. Use full recording scan.");
        var chunks = new ArrayList<Chunk>();
        var recorded = new LongOpenHashSet();
        double[] target = target(replay);
        BlockPos spawn = null;
        for (long position : valid.toLongArray()) {
            if (!((ServerLevelExt) level).flashback$shouldSendChunk(position)) continue;
            var pos = new ChunkPos(position);
            var chunk = level.getChunk(pos.x, pos.z);
            chunks.add(new Chunk(pos, SerializableChunkData.copyOf(level, chunk).write()));
            recorded.add(position);
            var candidate = SpawnSelector.candidate(level, chunk, target[0], target[1]);
            if (candidate != null && (spawn == null || SpawnSelector.distance(candidate, target[0], target[1])
                    < SpawnSelector.distance(spawn, target[0], target[1]))) spawn = candidate;
        }
        if (chunks.isEmpty()) throw new IllegalStateException("No recorded chunks available at this tick.");
        if (spawn == null) throw new IllegalStateException("No safe spawn found in recorded terrain.");
        var entities = new WorldEntities();
        entities.observe(replay, level, options, recorded::contains);
        return new Snapshot(levelData(replay, settings(level, name, terrain, rules, difficulty, options), spawn),
                List.copyOf(chunks), entities.regions(), replay.getReplayTick());
    }

    static CompoundTag levelData(ReplayServer replay, Settings selected, BlockPos spawn) {
        var registry = replay.registryAccess();
        var config = WorldDataConfiguration.DEFAULT;
        var options = selected.options();
        var settings = new LevelSettings(selected.name(), options.gameMode(), false, selected.difficulty(), true,
                WorldRuleWriter.create(config.enabledFeatures(), selected.rules()), config);
        var worldOptions = new net.minecraft.world.level.levelgen.WorldOptions(options.seed(), true, false);
        var dimensions = selected.terrain().dimensions(registry, WorldPresets.createNormalWorldDimensions(registry));
        var worldGen = WorldGenSettings.encode(registry.createSerializationContext(NbtOps.INSTANCE), worldOptions, dimensions)
                .getOrThrow();
        var data = new PrimaryLevelData(settings, worldOptions, selected.terrain().specialProperty(), Lifecycle.stable());
        data.setSpawn(LevelData.RespawnData.of(Level.OVERWORLD, spawn, 0, 0));
        data.setGameTime(selected.gameTime());
        data.setDayTime(options.time() < 0 ? selected.dayTime() : options.time());
        boolean rain = switch (options.weather()) {
            case RECORDED -> selected.raining();
            case CLEAR -> false;
            case RAIN, THUNDER -> true;
        };
        boolean thunder = switch (options.weather()) {
            case RECORDED -> selected.thundering();
            case THUNDER -> true;
            default -> false;
        };
        data.setRaining(rain);
        data.setThundering(thunder);
        var tag = data.createTag(registry, null);
        tag.put("WorldGenSettings", worldGen);
        return tag;
    }
}
