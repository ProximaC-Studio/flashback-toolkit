package studio.proximac.flashbacktoolkit.world;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.RegionFile;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Writes a new world in a staging directory and publishes it only after all files close. */
final class WorldSnapshotWriter {
    private WorldSnapshotWriter() {}

    static Path write(Path gameDirectory, String name, WorldSnapshot.Snapshot snapshot) throws IOException {
        Path saves = gameDirectory.resolve("saves");
        Files.createDirectories(saves);
        Path staging = Files.createTempDirectory(gameDirectory, ".flashback-toolkit-export-");
        Path destination = saves.resolve(name + "-" + UUID.randomUUID().toString().substring(0, 8));
        boolean published = false;
        try {
            CompoundTag root = new CompoundTag();
            root.put("Data", snapshot.levelData());
            NbtIo.writeCompressed(root, staging.resolve("level.dat"));
            Path regionDir = Files.createDirectory(staging.resolve("region"));
            Map<Long, java.util.List<WorldSnapshot.Chunk>> regions = new HashMap<>();
            for (var chunk : snapshot.chunks()) {
                var pos = chunk.position();
                long key = ((long) pos.getRegionX() << 32) | (pos.getRegionZ() & 0xffffffffL);
                regions.computeIfAbsent(key, ignored -> new java.util.ArrayList<>()).add(chunk);
            }
            var info = new RegionStorageInfo(name, Level.OVERWORLD, "chunk");
            for (var group : regions.values()) {
                var first = group.getFirst().position();
                Path file = regionDir.resolve("r." + first.getRegionX() + "." + first.getRegionZ() + ".mca");
                try (var region = new RegionFile(info, file, regionDir, false)) {
                    for (var chunk : group) {
                        try (var out = region.getChunkDataOutputStream(chunk.position())) {
                            NbtIo.write(chunk.data(), out);
                        }
                    }
                }
            }
            Files.move(staging, destination);
            published = true;
            return destination;
        } finally {
            if (!published) removeStaging(staging);
        }
    }

    private static void removeStaging(Path directory) throws IOException {
        try (var paths = Files.walk(directory)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
        }
    }
}
