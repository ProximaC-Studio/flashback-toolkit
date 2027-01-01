package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.ext.ServerLevelExt;
import com.moulberry.flashback.playback.ReplayServer;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import studio.proximac.flashbacktoolkit.ToolkitClient;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Drives small forward seeks on the replay server. Packet hooks mark only received chunks
 * and changes to those chunks. All access to the live replay world stays on its server thread.
 */
public final class WorldScan {
    private static final int STEP = 20;
    private static final int MAX_CHUNKS = 65_536;
    private enum Phase { FORWARD, REWIND, SCAN }
    private static volatile WorldScan active;
    private final ReplayServer replay;
    private final ResourceKey<Level> dimension;
    private final Path gameDirectory, staging;
    private final WorldSnapshot.Settings settings;
    private final int originalTick, total;
    private final double targetX, targetZ;
    private final Set<ChunkPos> recorded = new HashSet<>();
    private final LongOpenHashSet dirty = new LongOpenHashSet();
    private final LongOpenHashSet received = new LongOpenHashSet();
    private final Map<ChunkPos, WorldSnapshot.Chunk> pending = new HashMap<>();
    private final Map<ChunkPos, BlockPos> spawns = new HashMap<>();
    private final WorldEntities entities = new WorldEntities();
    private ServerLevel dirtyLevel;
    private Phase phase;
    private int requested;
    private int lastCompleted;
    private CompletableFuture<Void> writing = CompletableFuture.completedFuture(null);
    private volatile boolean cancelled;
    private volatile boolean exportCollected;
    private volatile int collectedChunks;
    private volatile boolean finishing;
    private volatile long lastProgress = System.nanoTime();
    private static volatile String status = "";

    private WorldScan(ReplayServer replay, ResourceKey<Level> dimension, Path gameDirectory,
                      WorldSnapshot.Settings settings, Path staging) {
        this.replay = replay;
        this.dimension = dimension;
        this.gameDirectory = gameDirectory;
        this.settings = settings;
        this.staging = staging;
        this.originalTick = replay.getReplayTick();
        this.total = replay.getTotalReplayTicks();
        var target = WorldSnapshot.target(replay);
        targetX = target[0];
        targetZ = target[1];
    }

    static void start(ReplayServer replay, ResourceKey<Level> dimension, Path gameDirectory,
                      String name, WorldTerrain terrain, WorldRuleValues rules,
                      net.minecraft.world.Difficulty difficulty, WorldOptions options) throws Exception {
        WorldSnapshot.check(replay);
        if (active != null) throw new IllegalStateException("A recording scan is already running.");
        var level = replay.getLevel(dimension);
        if (level == null) throw new IllegalStateException("The selected dimension is unavailable.");
        WorldSnapshot.checkDimension(replay, level);
        if (replay.getTotalReplayTicks() < 1) throw new IllegalStateException("The recording is empty.");
        var settings = WorldSnapshot.settings(level, name, terrain, rules, difficulty, options);
        var scan = new WorldScan(replay, dimension, gameDirectory, settings, WorldSnapshotWriter.staging(gameDirectory));
        active = scan;
        status = "Rewinding recording...";
        // A seek from tick zero to zero would not reload the initial snapshot.
        if (scan.originalTick == 0) {
            scan.phase = Phase.FORWARD;
            scan.requested = 1;
        } else {
            scan.phase = Phase.REWIND;
            scan.requested = 0;
        }
        replay.goToReplayTick(scan.requested);
    }

    public static boolean running() { return active != null; }
    public static boolean isScanning(ReplayServer replay) {
        var scan = active;
        return scan != null && scan.replay == replay && !scan.finishing;
    }
    static boolean canExportCollected() {
        var scan = active;
        return scan != null && !scan.finishing && scan.collectedChunks > 0;
    }
    static void exportCollected() {
        var scan = active;
        if (scan != null && !scan.finishing && scan.collectedChunks > 0) scan.exportCollected = true;
    }
    public static String status() { return status; }
    static void cancel() {
        var scan = active;
        if (scan != null && !scan.finishing) scan.cancelled = true;
    }

    /** Called by the chunk packet and block update hooks on the replay server thread. */
    public static void mark(ServerLevel level, long position, boolean fullChunk) {
        var scan = active;
        if (scan == null || scan.phase == Phase.FORWARD || scan.finishing || level == null
                || level.getServer() != scan.replay || !level.dimension().equals(scan.dimension)) return;
        synchronized (scan) {
        if (scan.finishing) return;
        try {
            if (fullChunk) scan.received.add(position);
            else if (!scan.received.contains(position) || !((ServerLevelExt) level).flashback$shouldSendChunk(position)) return;
            if (scan.dirtyLevel != null && scan.dirtyLevel != level) scan.flush();
            scan.dirtyLevel = level;
            scan.dirty.add(position);
        } catch (Exception | LinkageError e) {
            scan.abort(e, true);
        }
        }
    }

    /** Flush before the next tick can replace the dimension or its chunks. */
    public static void beforeNextTick(ReplayServer replay) {
        var scan = active;
        if (scan == null || scan.replay != replay || scan.finishing) return;
        synchronized (scan) {
            if (scan.finishing) return;
            try { scan.flush(); }
            catch (Exception | LinkageError e) { scan.abort(e, true); }
        }
    }

    private void flush() {
        if (dirtyLevel == null || dirty.isEmpty()) return;
        var level = dirtyLevel;
        for (long key : dirty.toLongArray()) {
            var pos = new ChunkPos(key);
            if (recorded.add(pos) && recorded.size() > MAX_CHUNKS)
                throw new IllegalStateException("Recording exceeds the 65,536 chunk limit.");
            var chunk = level.getChunk(pos.x, pos.z);
            pending.put(pos, new WorldSnapshot.Chunk(pos, SerializableChunkData.copyOf(level, chunk).write()));
            var spawn = SpawnSelector.candidate(level, chunk, targetX, targetZ);
            if (spawn == null) spawns.remove(pos); else spawns.put(pos, spawn);
        }
        dirty.clear();
        dirtyLevel = null;
    }

    /** Called after Flashback has processed the requested tick, on its server thread. */
    public static void actionsComplete(ReplayServer replay, int currentTick) {
        var scan = active;
        if (scan == null || scan.replay != replay || scan.finishing) return;
        synchronized (scan) {
        if (scan.finishing) return;
        try {
            if (scan.cancelled || !replay.replayPaused || Flashback.isExporting()) {
                scan.abort(new java.util.concurrent.CancellationException("Recording scan cancelled."), true);
                return;
            }
            if (replay.jumpToTick() >= 0) return;
            // Flashback advances targetTick one tick at a time during a seek.
            // These intermediate values are part of our own requested seek.
            if (scan.phase == Phase.SCAN && (currentTick < scan.lastCompleted || currentTick > scan.requested))
                throw new IllegalStateException("The playhead moved outside the scan range.");
            if (!ScanSeek.atTarget(currentTick, replay.getReplayTick(), scan.requested)) return;
            if (scan.phase == Phase.FORWARD) {
                scan.phase = Phase.REWIND;
                scan.requested = 0;
                replay.goToReplayTick(0);
                return;
            }
            if (!scan.writing.isDone()) return;
            scan.writing.join();
            scan.flush();
            var level = replay.getLevel(scan.dimension);
            if (level != null) scan.entities.observe(replay, level, scan.settings.options(),
                    key -> scan.recorded.contains(new ChunkPos(key)));
            if (!scan.pending.isEmpty()) {
                var batch = new ArrayList<>(scan.pending.values());
                scan.pending.clear();
                scan.writing = CompletableFuture.runAsync(() -> {
                    try { WorldSnapshotWriter.writeChunks(scan.staging, scan.settings.name(), batch); }
                    catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
                });
            }
            if (scan.phase == Phase.REWIND) scan.phase = Phase.SCAN;
            scan.lastCompleted = currentTick;
            scan.collectedChunks = scan.recorded.size();
            scan.lastProgress = System.nanoTime();
            status = "Scanning tick " + currentTick + " / " + scan.total + " · " + scan.recorded.size() + " chunks";
            if (currentTick >= scan.total || (scan.exportCollected && scan.collectedChunks > 0)) {
                scan.finish();
            } else {
                scan.requested = Math.min(scan.total, currentTick + STEP);
                replay.goToReplayTick(scan.requested);
            }
        } catch (Exception | LinkageError e) {
            scan.abort(e, true);
        }
        }
    }

    private void finish() {
        BlockPos spawn = null;
        for (var candidate : spawns.values()) {
            if (spawn == null || SpawnSelector.distance(candidate, targetX, targetZ)
                    < SpawnSelector.distance(spawn, targetX, targetZ)) spawn = candidate;
        }
        if (spawn == null) throw new IllegalStateException("No safe spawn found in recorded terrain.");
        var levelData = WorldSnapshot.levelData(replay, settings, spawn);
        var entityRegions = entities.regions();
        var positions = Set.copyOf(recorded).stream().toList();
        finishing = true;
        replay.replayPaused = true;
        replay.goToReplayTick(originalTick);
        status = "Validating and saving world...";
        writing.whenCompleteAsync((unused, failure) -> {
            try {
                if (failure != null) throw new IllegalStateException("Chunk writing failed.", failure);
                var path = WorldSnapshotWriter.finish(gameDirectory, staging, settings.name(), levelData, entityRegions, positions);
                status = "Saved " + positions.size() + " chunks and " + entities.size() + " entities at " + path;
                WorldConverter.notifyClient("World saved: " + path.getFileName());
            } catch (Exception e) {
                status = "World export failed: " + e.getMessage();
                ToolkitClient.LOGGER.error("World scan export failed", e);
                WorldConverter.notifyClient(status);
            } finally {
                cleanup(staging);
                if (active == this) active = null;
            }
        });
    }

    private void abort(Throwable error, boolean restore) {
        if (finishing) return;
        finishing = true;
        if (restore) {
            replay.replayPaused = true;
            replay.goToReplayTick(originalTick);
        }
        if (error instanceof java.util.concurrent.CancellationException) {
            status = "Scan cancelled. No world was saved. You can export a snapshot or start another scan.";
        } else {
            status = "World scan stopped: " + (error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage());
            ToolkitClient.LOGGER.warn("World scan stopped", error);
        }
        WorldConverter.notifyClient(status);
        writing.whenCompleteAsync((unused, failure) -> {
            cleanup(staging);
            if (active == this) active = null;
        });
    }

    /** Also handles a replay closing while the scan is waiting for its next server callback. */
    public static void clientTick() {
        var scan = active;
        if (scan == null || scan.finishing) return;
        boolean closed = Flashback.getReplayServer() != scan.replay;
        boolean timeout = System.nanoTime() - scan.lastProgress > 120_000_000_000L;
        if (closed || timeout || scan.cancelled) {
            synchronized (scan) {
                if (scan.finishing) return;
                scan.abort(closed ? new IllegalStateException("Replay closed.")
                        : scan.cancelled ? new java.util.concurrent.CancellationException("Recording scan cancelled.")
                        : new IllegalStateException("Replay scan timed out."), !closed);
            }
        }
    }

    private static void cleanup(Path staging) {
        try { WorldSnapshotWriter.removeStaging(staging); }
        catch (Exception e) { ToolkitClient.LOGGER.warn("Could not remove world staging directory {}", staging, e); }
    }
}
