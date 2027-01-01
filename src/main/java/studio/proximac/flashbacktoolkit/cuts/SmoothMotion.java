package studio.proximac.flashbacktoolkit.cuts;

import com.moulberry.flashback.Flashback;
import com.moulberry.flashback.state.EditorStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Interpolates render poses without modifying the replay world or its entities. */
public final class SmoothMotion {
    private record Pose(EntityType<?> type, double x, double y, double z,
                        float body, float head, float pitch) {}
    public record CameraPose(Vec3 position, float yaw, float pitch) {}

    private static MotionClock clock;
    private static List<CutRange> activeCuts = List.of();
    private static Object dimension, scene;
    private static Map<UUID, Pose> previous = Map.of(), origins = Map.of();
    private static CameraPose lastCamera, cameraOrigin;
    private static double weight = 1;
    private static boolean enabled;
    private static List<CutRange> exportCuts;
    private static double exportSource, exportSeconds;

    private SmoothMotion() {}

    public static void exportFrame(List<CutRange> cuts, double source, double seconds) {
        exportCuts = cuts;
        exportSource = source;
        exportSeconds = seconds;
    }

    public static void finishExport() {
        exportCuts = null;
        reset();
    }

    private static void reset() {
        clock = null;
        activeCuts = List.of();
        previous = origins = Map.of();
        lastCamera = cameraOrigin = null;
        dimension = scene = null;
        weight = 1;
        enabled = false;
    }

    /** Called before the main camera is set up for each rendered frame. */
    public static void beginFrame(float partialTick) {
        var client = Minecraft.getInstance();
        if (client.level == null) { reset(); return; }
        List<CutRange> cuts;
        double source, seconds;
        Object currentScene;
        if (Flashback.isExporting() && exportCuts != null) {
            cuts = exportCuts;
            source = exportSource;
            seconds = exportSeconds;
            currentScene = exportCuts;
        } else {
            var replay = Flashback.getReplayServer();
            var state = EditorStateManager.getCurrent();
            if (replay == null || state == null || replay.replayPaused || !CutEditor.previewEnabled()) {
                reset();
                return;
            }
            long stamp = state.acquireRead();
            try {
                var s = state.getCurrentScene(stamp);
                currentScene = s;
                cuts = ((CutSceneAccess) s).toolkit$getCuts();
            } finally {
                state.release(stamp);
            }
            source = replay.getReplayTick();
            seconds = System.nanoTime() / 1_000_000_000.0;
        }
        if (cuts.stream().noneMatch(c -> c.mode() == CutMode.SMOOTH_MOVEMENT)) {
            reset();
            return;
        }
        Object currentDimension = client.level.dimension();
        if (clock == null || !activeCuts.equals(cuts) || dimension != currentDimension || scene != currentScene) {
            reset();
            clock = new MotionClock();
            activeCuts = List.copyOf(cuts);
            dimension = currentDimension;
            scene = currentScene;
        }
        enabled = true;
        if (clock.advance(cuts, source, seconds)) {
            origins = previous;
            cameraOrigin = lastCamera;
        }
        weight = clock.weight();
        if (weight >= 1) {
            origins = Map.of();
            cameraOrigin = null;
        }
        // Capture every loaded entity, including those outside the current camera frustum.
        var raw = new HashMap<UUID, Pose>();
        for (var entity : client.level.entitiesForRendering()) {
            double x = Mth.lerp(partialTick, entity.xOld, entity.getX());
            double y = Mth.lerp(partialTick, entity.yOld, entity.getY());
            double z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
            float body = entity.getYRot(partialTick), head = body;
            if (entity instanceof LivingEntity living) {
                body = Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot);
                head = Mth.rotLerp(partialTick, living.yHeadRotO, living.yHeadRot);
            }
            raw.put(entity.getUUID(), new Pose(entity.getType(), x, y, z, body, head, entity.getXRot(partialTick)));
        }
        previous = raw;
    }

    public static boolean hasOrigin(Entity entity) {
        if (!enabled || weight >= 1) return false;
        Pose pose = origins.get(entity.getUUID());
        return pose != null && pose.type() == entity.getType();
    }

    public static void applyEntity(Entity entity, EntityRenderState state) {
        if (!hasOrigin(entity)) return;
        Pose from = origins.get(entity.getUUID());
        state.x = MotionMath.lerp(from.x(), state.x, weight);
        state.y = MotionMath.lerp(from.y(), state.y, weight);
        state.z = MotionMath.lerp(from.z(), state.z, weight);
        if (state instanceof LivingEntityRenderState living) {
            float targetBody = living.bodyRot;
            float targetHead = targetBody + living.yRot;
            float body = MotionMath.angle(from.body(), targetBody, weight);
            float head = MotionMath.angle(from.head(), targetHead, weight);
            living.bodyRot = body;
            living.yRot = Mth.wrapDegrees(head - body);
            float pitch = living.isUpsideDown ? -from.pitch() : from.pitch();
            living.xRot = MotionMath.angle(pitch, living.xRot, weight);
        }
    }

    /** Save the unmodified camera pose and return its interpolated render pose. */
    public static CameraPose camera(Vec3 position, float yaw, float pitch) {
        CameraPose raw = new CameraPose(position, yaw, pitch);
        if (!enabled) return raw;
        lastCamera = raw;
        if (cameraOrigin == null || weight >= 1) return raw;
        Vec3 from = cameraOrigin.position();
        return new CameraPose(new Vec3(
                MotionMath.lerp(from.x, position.x, weight),
                MotionMath.lerp(from.y, position.y, weight),
                MotionMath.lerp(from.z, position.z, weight)),
                MotionMath.angle(cameraOrigin.yaw(), yaw, weight),
                MotionMath.angle(cameraOrigin.pitch(), pitch, weight));
    }
}
