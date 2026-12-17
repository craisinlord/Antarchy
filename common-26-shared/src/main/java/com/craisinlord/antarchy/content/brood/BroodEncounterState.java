package com.craisinlord.antarchy.content.brood;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;

public final class BroodEncounterState {
    public enum Phase {
        SEALED, WAKING, DEFENDERS, RUPTURING, FINISHER, CLEARED, EXTRACTED, COOLDOWN
    }

    private final UUID id;
    private Phase phase = Phase.SEALED;
    private final Map<UUID, Integer> required = new HashMap<>();
    private final Set<Integer> defeated = new HashSet<>();
    private final Set<UUID> bonus = new HashSet<>();
    private final Set<UUID> fighters = new HashSet<>();
    public static final int EXTRA_SLOT_BASE = 129;
    public static final int MAX_FOOD = 6;
    private int extra;
    private long cooldownUntil;
    private int group;
    private int foodConsumed;
    private int eggs;
    private int pendingBonus;
    private Identifier queuedType;
    private BlockPos queuedPosition;
    private int queuedSlot;
    private boolean rewardClaimed;
    private long abandonedSince = -1;
    private long nextBirth;

    public BroodEncounterState() {
        this(UUID.randomUUID());
    }

    private BroodEncounterState(UUID id) {
        this.id = id;
    }

    public UUID id() { return id; }
    public Phase phase() { return phase; }
    public void phase(Phase phase) { this.phase = phase; }
    public int group() { return group; }
    public void group(int group) { this.group = group; }
    public int foodConsumed() { return foodConsumed; }

    public int pendingBonus() { return pendingBonus; }
    public int visibleEggs() { return eggs + pendingBonus; }
    public boolean bonusDefeated() { return pendingBonus == 0 && bonus.isEmpty(); }
    public boolean hostile() { return phase != Phase.COOLDOWN && phase != Phase.EXTRACTED; }

    public Identifier queuedType() { return queuedType; }
    public BlockPos queuedPosition() { return queuedPosition; }
    public int queuedSlot() { return queuedSlot; }
    public void queueBirth(Identifier type, int slot, BlockPos pos, long when) {
        queuedType = type;
        queuedSlot = slot;
        queuedPosition = pos.immutable();
        nextBirth = when;
    }
    public void clearBirth() { queuedType = null; queuedPosition = null; }
    public void deliveredBonus() {
        pendingBonus = Math.max(0, pendingBonus - 1);
    }
    public void hatchEggs() {
        pendingBonus += eggs;
        eggs = 0;
    }

    public int extra() { return extra; }
    public void extra(int extra) { this.extra = Math.clamp(extra, 0, 7); }
    public static int extraSlot(int group, int index) { return EXTRA_SLOT_BASE + group * 8 + index; }
    public long cooldownUntil() { return cooldownUntil; }
    public void cooldownUntil(long time) { cooldownUntil = time; }
    public Set<UUID> fighters() { return Set.copyOf(fighters); }
    public boolean addFighter(UUID player) { return fighters.add(player); }
    public long abandonedSince() { return abandonedSince; }
    public void abandonedSince(long time) { abandonedSince = time; }
    public long nextBirth() { return nextBirth; }
    public void nextBirth(long time) { nextBirth = time; }
    public Map<UUID, Integer> required() { return Map.copyOf(required); }
    public Set<UUID> bonus() { return Set.copyOf(bonus); }
    public int aliveCount() { return required.size() + bonus.size(); }
    public boolean hasRequiredSlot(int slot) { return required.containsValue(slot); }
    public int defeatedCount() { return defeated.size(); }
    public boolean defeated(int slot) { return defeated.contains(slot); }

    public boolean trackRequired(UUID entity, int slot) {
        if (slot < 0 || defeated.contains(slot) || required.containsValue(slot)) {
            return false;
        }
        return required.putIfAbsent(entity, slot) == null;
    }

    public boolean recordDeath(UUID entity) {
        Integer slot = required.remove(entity);
        bonus.remove(entity);
        return slot != null && defeated.add(slot);
    }

    public void forgetMissing(UUID entity) {
        required.remove(entity);
        bonus.remove(entity);
    }

    public void trackBonus(UUID entity) { bonus.add(entity); }

    public boolean consumeFood() {
        if (foodConsumed >= MAX_FOOD || phase != Phase.DEFENDERS) {
            return false;
        }
        foodConsumed++;
        eggs++;
        return true;
    }

    public boolean claimReward() {
        if (rewardClaimed || phase != Phase.CLEARED) {
            return false;
        }
        rewardClaimed = true;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("Id", UUIDUtil.CODEC, id);
        tag.putString("Phase", phase.name());
        tag.putInt("Group", group);
        tag.putInt("FoodConsumed", foodConsumed);
        tag.putInt("Eggs", eggs);
        tag.putInt("PendingBonus", pendingBonus);
        if (queuedType != null && queuedPosition != null) {
            tag.putString("QueuedType", queuedType.toString());
            tag.putLong("QueuedPosition", queuedPosition.asLong());
            tag.putInt("QueuedSlot", queuedSlot);
        }
        tag.putBoolean("RewardClaimed", rewardClaimed);
        tag.putLong("AbandonedSince", abandonedSince);
        tag.putLong("NextBirth", nextBirth);
        tag.putInt("Extra", extra);
        tag.putLong("CooldownUntil", cooldownUntil);
        tag.putIntArray("Defeated", defeated.stream().mapToInt(Integer::intValue).sorted().toArray());
        ListTag owned = new ListTag();
        required.forEach((entity, slot) -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Entity", UUIDUtil.CODEC, entity);
            entry.putInt("Slot", slot);
            owned.add(entry);
        });
        tag.put("Required", owned);
        ListTag extras = new ListTag();
        bonus.forEach(entity -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Entity", UUIDUtil.CODEC, entity);
            extras.add(entry);
        });
        tag.put("Bonus", extras);
        ListTag fought = new ListTag();
        fighters.forEach(entity -> {
            CompoundTag entry = new CompoundTag();
            entry.store("Entity", UUIDUtil.CODEC, entity);
            fought.add(entry);
        });
        tag.put("Fighters", fought);
        return tag;
    }

    public static BroodEncounterState load(CompoundTag tag) {
        BroodEncounterState state = new BroodEncounterState(tag.read("Id", UUIDUtil.CODEC).orElseThrow());
        state.phase = Phase.valueOf(tag.getStringOr("Phase", ""));
        state.group = Math.max(0, tag.getIntOr("Group", 0));
        state.foodConsumed = Math.clamp(tag.getIntOr("FoodConsumed", 0), 0, MAX_FOOD);
        state.eggs = Math.clamp(tag.getIntOr("Eggs", 0), 0, MAX_FOOD);
        state.pendingBonus = Math.clamp(tag.getIntOr("PendingBonus", 0), 0, MAX_FOOD);
        if (tag.contains("QueuedType")) {
            state.queuedType = Identifier.tryParse(tag.getStringOr("QueuedType", ""));
            state.queuedPosition = BlockPos.of(tag.getLongOr("QueuedPosition", 0L));
            state.queuedSlot = tag.getIntOr("QueuedSlot", 0);
        }
        state.rewardClaimed = tag.getBooleanOr("RewardClaimed", false);
        state.abandonedSince = tag.contains("AbandonedSince") ? tag.getLongOr("AbandonedSince", 0L) : -1;
        state.nextBirth = tag.getLongOr("NextBirth", 0L);
        for (int slot : tag.getIntArray("Defeated").orElseGet(() -> new int[0])) {
            if (slot >= 0 && slot < EXTRA_SLOT_BASE + 64) {
                state.defeated.add(slot);
            }
        }
        ListTag owned = tag.getListOrEmpty("Required");
        for (int i = 0; i < owned.size(); i++) {
            CompoundTag entry = owned.getCompound(i).orElseThrow();
            state.trackRequired(entry.read("Entity", UUIDUtil.CODEC).orElseThrow(), entry.getIntOr("Slot", 0));
        }
        ListTag extras = tag.getListOrEmpty("Bonus");
        for (int i = 0; i < extras.size(); i++) {
            state.bonus.add(extras.getCompound(i).orElseThrow().read("Entity", UUIDUtil.CODEC).orElseThrow());
        }
        state.extra(tag.getIntOr("Extra", 0));
        state.cooldownUntil = tag.getLongOr("CooldownUntil", 0L);
        ListTag fought = tag.getListOrEmpty("Fighters");
        for (int i = 0; i < fought.size(); i++) {
            fought.getCompound(i).flatMap(entry -> entry.read("Entity", UUIDUtil.CODEC)).ifPresent(state.fighters::add);
        }
        return state;
    }
}
