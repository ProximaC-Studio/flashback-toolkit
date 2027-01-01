package studio.proximac.flashbacktoolkit.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Stages, validates and publishes a new world without touching existing saves. */
final class WorldSnapshotWriter {
    private WorldSnapshotWriter() {}

    static Path staging(Path gameDirectory) throws IOException {
        Files.createDirectories(gameDirectory.resolve("saves"));
        return Files.createTempDirectory(gameDirectory, ".flashback-toolkit-export-");
    }

    static Path write(Path gameDirectory, String name, WorldSnapshot.Snapshot snapshot) throws IOException {
        Path staging = staging(gameDirectory);
        try {
            writeChunks(staging, name, snapshot.chunks());
            return finish(gameDirectory, staging, name, snapshot.levelData(), snapshot.entities(), 
                    snapshot.chunks().stream().map(WorldSnapshot.Chunk::position).toList());
        } finally {
            removeStaging(staging);
        }
    }

    static void writeChunks(Path staging, String name, List<WorldSnapshot.Chunk> chunks) throws IOException {
        var entries = new HashMap<ChunkPos, CompoundTag>();
        for (var chunk : chunks) entries.put(chunk.position(), chunk.data());
        writeRegions(staging, name, "region", "chunk", entries);
    }

    private static void writeRegions(Path staging, String name, String folder, String type,
                                     Map<ChunkPos, CompoundTag> entries) throws IOException {
        Path dir = Files.createDirectories(staging.resolve(folder));
        Map<Long, List<Map.Entry<ChunkPos, CompoundTag>>> groups = group(entries);
        var info = new RegionStorageInfo(name, Level.OVERWORLD, type);
        for (var group : groups.values()) {
            var first = group.getFirst().getKey();
            try (var region = new RegionFile(info, regionPath(dir, first), dir, false)) {
                for (var entry : group) try (var out = region.getChunkDataOutputStream(entry.getKey())) {
                    NbtIo.write(entry.getValue(), out);
                }
            }
        }
    }

    static Path finish(Path gameDirectory, Path staging, String name, CompoundTag levelData,
                       Map<ChunkPos, CompoundTag> entities, List<ChunkPos> chunks) throws IOException {
        if (chunks.isEmpty()) throw new IOException("No recorded chunks were collected.");
        var root = new CompoundTag();
        root.put("Data", levelData);
        NbtIo.writeCompressed(root, staging.resolve("level.dat"));
        if (!entities.isEmpty()) writeRegions(staging, name, "entities", "entities", entities);
        validate(staging, name, chunks, entities);
        Path destination = gameDirectory.resolve("saves").resolve(name + "-" + UUID.randomUUID().toString().substring(0, 8));
        Files.move(staging, destination);
        return destination;
    }

    private static void validate(Path staging, String name, List<ChunkPos> chunks,
                                 Map<ChunkPos, CompoundTag> entities) throws IOException {
        var root = NbtIo.readCompressed(staging.resolve("level.dat"), NbtAccounter.unlimitedHeap());
        var data = root.getCompound("Data").orElseThrow(() -> new IOException("Missing world data."));
        if (!data.contains("WorldGenSettings")) throw new IOException("Missing world generation settings.");
        var positions = new HashMap<ChunkPos, CompoundTag>();
        for (var pos : chunks) positions.put(pos, new CompoundTag());
        if (positions.size() != chunks.size()) throw new IOException("Duplicate chunk coordinates.");
        var dir = staging.resolve("region");
        var info = new RegionStorageInfo(name, Level.OVERWORLD, "chunk");
        for (var group : group(positions).values()) {
            try (var region = new RegionFile(info, regionPath(dir, group.getFirst().getKey()), dir, false)) {
                for (var entry : group) {
                    var pos = entry.getKey();
                    if (!region.hasChunk(pos)) throw new IOException("Missing chunk " + pos);
                    try (var in = region.getChunkDataInputStream(pos)) {
                        if (in == null) throw new IOException("Unreadable chunk " + pos);
                        var tag = NbtIo.read(in, NbtAccounter.unlimitedHeap());
                        if (tag.getIntOr("xPos", Integer.MIN_VALUE) != pos.x ||
                                tag.getIntOr("zPos", Integer.MIN_VALUE) != pos.z)
                            throw new IOException("Chunk coordinates do not match " + pos);
                        if (net.minecraft.world.level.chunk.storage.SerializableChunkData.getChunkStatusFromTag(tag)
                                != net.minecraft.world.level.chunk.status.ChunkStatus.FULL)
                            throw new IOException("Chunk is not fully generated: " + pos);
                    }
                }
            }
        }
        if (!entities.isEmpty()) {
            var entityDir = staging.resolve("entities");
            var entityInfo = new RegionStorageInfo(name, Level.OVERWORLD, "entities");
            for (var group : group(entities).values()) {
                try (var region = new RegionFile(entityInfo, regionPath(entityDir, group.getFirst().getKey()), entityDir, false)) {
                    for (var entry : group) {
                        try (var in = region.getChunkDataInputStream(entry.getKey())) {
                            if (in == null) throw new IOException("Missing entity chunk " + entry.getKey());
                            var tag = NbtIo.read(in, NbtAccounter.unlimitedHeap());
                            var position = tag.getIntArray("Position").orElseThrow(() -> new IOException("Missing entity position."));
                            if (position.length != 2 || position[0] != entry.getKey().x || position[1] != entry.getKey().z
                                    || tag.getList("Entities").isEmpty())
                                throw new IOException("Invalid entity chunk " + entry.getKey());
                        }
                    }
                }
            }
        }
    }

    private static Map<Long, List<Map.Entry<ChunkPos, CompoundTag>>> group(Map<ChunkPos, CompoundTag> entries) {
        Map<Long, List<Map.Entry<ChunkPos, CompoundTag>>> groups = new HashMap<>();
        for (var entry : entries.entrySet()) {
            var pos = entry.getKey();
            long key = ((long) pos.getRegionX() << 32) | (pos.getRegionZ() & 0xffffffffL);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(entry);
        }
        return groups;
    }

    private static Path regionPath(Path dir, ChunkPos pos) {
        return dir.resolve("r." + pos.getRegionX() + "." + pos.getRegionZ() + ".mca");
    }

    static void removeStaging(Path directory) throws IOException {
        if (!Files.exists(directory)) return;
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
