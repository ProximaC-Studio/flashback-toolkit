package studio.proximac.flashbacktoolkit.world;

import com.moulberry.flashback.playback.ReplayServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Last observed entity state, keyed by UUID so moving entities are never duplicated. */
final class WorldEntities {
    record Entry(ChunkPos chunk, CompoundTag data) {}
    private final Map<UUID, Entry> entries = new HashMap<>();

    void observe(ReplayServer replay, ServerLevel level, WorldOptions options, java.util.function.LongPredicate recorded) {
        if (!options.entities() || level == null) return;
        for (Entity entity : level.getAllEntities()) {
            if (entity.isRemoved() || entity.isPassenger() || replay.getReplayViewers().contains(entity)) continue;
            ChunkPos pos = entity.chunkPosition();
            if (!recorded.test(pos.toLong())) continue;
            Entity saved = entity;
            if (entity instanceof Player player) {
                if (!options.playerMarkers()) continue;
                var stand = EntityType.ARMOR_STAND.create(level, EntitySpawnReason.LOAD);
                if (stand == null) continue;
                stand.setPos(entity.getX(), entity.getY(), entity.getZ());
                stand.setYRot(entity.getYRot());
                var head = new ItemStack(Items.PLAYER_HEAD);
                head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(player.getGameProfile()));
                stand.setItemSlot(EquipmentSlot.HEAD, head);
                for (var slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND,
                        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    stand.setItemSlot(slot, player.getItemBySlot(slot).copy());
                }
                stand.setUUID(entity.getUUID());
                stand.setCustomName(entity.getDisplayName());
                stand.setCustomNameVisible(true);
                stand.setNoGravity(true);
                stand.setShowArms(true);
                saved = stand;
            }
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            if (!saved.save(output)) continue;
            if (entries.size() >= 100_000 && !entries.containsKey(entity.getUUID()))
                throw new IllegalStateException("Entity limit of 100,000 exceeded.");
            entries.put(entity.getUUID(), new Entry(pos, output.buildResult()));
        }
    }

    Map<ChunkPos, CompoundTag> regions() {
        Map<ChunkPos, ListTag> grouped = new HashMap<>();
        for (var entry : entries.values()) grouped.computeIfAbsent(entry.chunk(), k -> new ListTag()).add(entry.data());
        Map<ChunkPos, CompoundTag> result = new HashMap<>();
        grouped.forEach((pos, list) -> {
            var tag = NbtUtils.addCurrentDataVersion(new CompoundTag());
            tag.putIntArray("Position", new int[]{pos.x, pos.z});
            tag.put("Entities", list);
            result.put(pos, tag);
        });
        return result;
    }

    int size() { return entries.size(); }
}
