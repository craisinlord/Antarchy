package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.horde.CavarynHordeManager;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.saveddata.SavedData;

public final class BroodEncounterManager extends SavedData {
    private final Map<UUID, Long> relief = new HashMap<>();
    private final Map<BlockPos, BroodEncounterController> loaded = new HashMap<>();
    private final Map<BlockPos, Rotation> orientations = new HashMap<>();

    public void relief(UUID player, long until) {
        relief.merge(player, until, Math::max);
        setDirty();
    }

    public boolean suppresses(ServerLevel level, ServerPlayer player) {
        if (relief.getOrDefault(player.getUUID(), 0L) > level.getGameTime()) {
            return true;
        }
        return loaded.values().stream().anyMatch(controller -> valid(level, controller) && controller.active()
                && controller.worldBounds().contains(player.position()));
    }

    public boolean shelters(ServerLevel level, ServerPlayer player) {
        if (relief.getOrDefault(player.getUUID(), 0L) > level.getGameTime()) {
            return true;
        }
        return loaded.values().stream().anyMatch(controller -> valid(level, controller)
                && (controller.active() || !controller.profile().isWild())
                && controller.worldBounds().contains(player.position()));
    }

    public boolean canWake(ServerLevel level, BroodEncounterController candidate) {
        for (var player : level.players()) {
            if (candidate.worldBounds().contains(player.position())
                    && CavarynHordeManager.isPlayerInActiveEncounter(level, player)) {
                return false;
            }
        }
        return loaded.values().stream().noneMatch(other -> other != candidate && valid(level, other) && other.active()
                && other.worldBounds().intersects(candidate.worldBounds()));
    }

    private static boolean valid(ServerLevel level, BroodEncounterController controller) {
        return level.hasChunkAt(controller.position())
                && level.getBlockEntity(controller.position()) instanceof BroodWombBlockEntity entity
                && entity.encounter() == controller;
    }

    public void register(BlockPos pos, BroodEncounterController controller) {
        if (loaded.get(pos) == controller && orientations.get(pos) == controller.rotation()) {
            return;
        }
        unregister(pos);
        loaded.put(pos.immutable(), controller);
        orientations.put(pos.immutable(), controller.rotation());
    }

    public void unregister(BlockPos pos) {
        loaded.remove(pos);
        orientations.remove(pos);
    }

    private final Map<UUID, Ownership> entities = new HashMap<>();
    private final Set<UUID> retired = new HashSet<>();
    private final ArrayDeque<UUID> retirementQueue = new ArrayDeque<>();

    public static BroodEncounterManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(BroodEncounterManager::new,
                BroodEncounterManager::load, null), "antarchy_brood_encounters");
    }

    public void track(UUID entity, UUID encounter, BlockPos womb, BlockPos lastPosition) {
        entities.put(entity, new Ownership(encounter, womb.immutable(), lastPosition.immutable(), false));
        setDirty();
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) {
            return;
        }
        BroodEncounterManager manager = get(level);
        int retirementBudget = Math.min(32, manager.retirementQueue.size());
        for (int i = 0; i < retirementBudget; i++) {
            UUID id = manager.retirementQueue.removeFirst();
            boolean found = false;
            for (ServerLevel dimension : level.getServer().getAllLevels()) {
                var entity = dimension.getEntity(id);
                if (entity != null) {
                    entity.discard();
                    manager.retired.remove(id);
                    manager.setDirty();
                    found = true;
                    break;
                }
            }
            if (!found) {
                manager.retirementQueue.addLast(id);
            }
        }
        for (var controller : List.copyOf(manager.loaded.values())) {
            if (!valid(level, controller)) {
                manager.unregister(controller.position());
            }
        }
        manager.relief.values().removeIf(until -> until <= level.getGameTime());
    }

    public boolean confirmedDead(UUID entity, UUID encounter) {
        Ownership owner = entities.get(entity);
        return owner != null && owner.encounter.equals(encounter) && owner.dead;
    }

    public void seen(UUID entity, BlockPos at) {
        Ownership owner = entities.get(entity);
        if (owner != null && !owner.dead && ChunkPos.asLong(owner.lastPosition) != ChunkPos.asLong(at)) {
            entities.put(entity, new Ownership(owner.encounter, owner.womb, at.immutable(), false));
            setDirty();
        }
    }

    public boolean vanished(ServerLevel level, UUID entity) {
        Ownership owner = entities.get(entity);
        return owner != null && !owner.dead && level.areEntitiesLoaded(ChunkPos.asLong(owner.lastPosition));
    }

    public void retire(UUID entity) {
        entities.remove(entity);
        if (retired.add(entity)) {
            retirementQueue.addLast(entity);
        }
        setDirty();
    }

    public void forget(UUID entity) {
        if (entities.remove(entity) != null) {
            setDirty();
        }
    }

    public static void recordDeath(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !entity.isDeadOrDying()) {
            return;
        }
        BroodEncounterManager manager = get(level);
        Ownership owner = manager.entities.get(entity.getUUID());
        if (owner != null) {
            manager.entities.put(entity.getUUID(), new Ownership(owner.encounter, owner.womb,
                    entity.blockPosition(), true));
            manager.setDirty();
        }
    }

    private static BroodEncounterManager load(CompoundTag tag, HolderLookup.Provider registries) {
        BroodEncounterManager manager = new BroodEncounterManager();
        ListTag retiredTags = tag.getList("Retired", Tag.TAG_COMPOUND);
        for (int i = 0; i < retiredTags.size(); i++) {
            manager.retired.add(retiredTags.getCompound(i).getUUID("Entity"));
        }
        ListTag list = tag.getList("Entities", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            manager.entities.put(entry.getUUID("Entity"), new Ownership(entry.getUUID("Encounter"),
                    BlockPos.of(entry.getLong("Womb")), BlockPos.of(entry.getLong("LastPosition")), entry.getBoolean("Dead")));
        }
        ListTag reliefTags = tag.getList("Relief", Tag.TAG_COMPOUND);
        for (int i = 0; i < reliefTags.size(); i++) {
            CompoundTag entry = reliefTags.getCompound(i);
            manager.relief.put(entry.getUUID("Player"), entry.getLong("Until"));
        }
        manager.retirementQueue.addAll(manager.retired);
        return manager;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag retiredTags = new ListTag();
        retired.forEach(id -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Entity", id);
            retiredTags.add(entry);
        });
        tag.put("Retired", retiredTags);
        ListTag list = new ListTag();
        entities.forEach((id, owner) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Entity", id);
            entry.putUUID("Encounter", owner.encounter);
            entry.putLong("Womb", owner.womb.asLong());
            entry.putLong("LastPosition", owner.lastPosition.asLong());
            entry.putBoolean("Dead", owner.dead);
            list.add(entry);
        });
        tag.put("Entities", list);
        ListTag reliefTags = new ListTag();
        relief.forEach((player, until) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", player);
            entry.putLong("Until", until);
            reliefTags.add(entry);
        });
        tag.put("Relief", reliefTags);
        return tag;
    }

    private record Ownership(UUID encounter, BlockPos womb, BlockPos lastPosition, boolean dead) {}
}
