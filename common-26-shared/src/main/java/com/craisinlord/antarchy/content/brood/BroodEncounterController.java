package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

public final class BroodEncounterController {
    private static final int COOLDOWN_TICKS = 20 * 60 * 30;
    private static final int MAX_EXTRA_PER_GROUP = 3;
    private final BroodWombBlockEntity womb;
    private final BroodEncounterProfile profile;
    private final int requiredCount;
    private BroodEncounterState state;
    private net.minecraft.world.phys.AABB cachedBounds;
    private net.minecraft.world.level.block.Rotation cachedRotation;

    public BroodEncounterController(BroodWombBlockEntity womb, BroodEncounterProfile profile, BroodEncounterState state) {
        this.womb = womb;
        this.profile = profile;
        this.requiredCount = profile.requiredCount();
        this.state = state;
    }

    public BroodEncounterState state() { return state; }
    public BroodEncounterProfile profile() { return profile; }

    public float charge() {
        return Math.min(1.0F, state.defeatedCount() / (float) (requiredCount + state.extra() * profile.groups().size()));
    }

    public boolean active() {
        return switch (state.phase()) {
            case WAKING, DEFENDERS, RUPTURING, FINISHER -> true;
            default -> false;
        };
    }

    public BlockPos position() { return womb.getBlockPos(); }

    public BlockPos worldPosition(BlockPos local) {
        return womb.getBlockPos().offset(local.rotate(rotation()));
    }

    public net.minecraft.world.level.block.Rotation rotation() {
        var facing = womb.getBlockState().getValue(com.craisinlord.antarchy.content.block.BroodWombBlock.FACING);
        return switch (facing) {
            case EAST -> net.minecraft.world.level.block.Rotation.CLOCKWISE_90;
            case SOUTH -> net.minecraft.world.level.block.Rotation.CLOCKWISE_180;
            case WEST -> net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90;
            default -> net.minecraft.world.level.block.Rotation.NONE;
        };
    }

    public net.minecraft.world.phys.AABB worldBounds() {
        var rotation = rotation();
        if (cachedBounds == null || cachedRotation != rotation) {
            cachedRotation = rotation;
            cachedBounds = profile.worldBounds(womb.getBlockPos(), rotation);
        }
        return cachedBounds;
    }

    public boolean wake(ServerLevel level) {
        if (state.phase() != BroodEncounterState.Phase.SEALED || !canSpawn(level)
                || !BroodEncounterManager.get(level).canWake(level, this)) {
            return false;
        }
        sound(level, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_WAKE.get());
        state.phase(BroodEncounterState.Phase.WAKING);
        state.nextBirth(level.getGameTime());
        attention(level, 15);
        changed();
        return true;
    }

    public boolean death(UUID entity) {
        boolean advanced = state.recordDeath(entity);
        if (advanced) {
            changed();
        }
        return advanced;
    }

    public boolean report(ServerLevel level, BlockPos antenna) {
        long now = level.getGameTime();
        if (state.phase() != BroodEncounterState.Phase.SEALED && !active()
                || !canSpawn(level) || now - state.lastAlarm() < 200) {
            return false;
        }
        state.lastAlarm(now);
        state.reportedAntenna(antenna);
        Vec3 from = Vec3.atCenterOf(antenna);
        Vec3 to = Vec3.atCenterOf(womb.getBlockPos()).add(0, 0.5, 0);
        for (int i = 0; i <= 12; i++) {
            Vec3 at = from.lerp(to, i / 12.0);
            level.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE,
                    at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        wake(level);
        changed();
        return true;
    }

    public void tick(ServerLevel level) {
        BroodEncounterManager.get(level).register(womb.getBlockPos(), this);
        if (!canSpawn(level)) {
            return;
        }
        long now = level.getGameTime();
        if (Math.floorMod(now + womb.getBlockPos().asLong(), 5) != 0) {
            return;
        }
        if (state.phase() == BroodEncounterState.Phase.COOLDOWN) {
            if (now >= state.cooldownUntil()) {
                state.phase(BroodEncounterState.Phase.SEALED);
                sound(level, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get());
                changed();
            }
            return;
        }
        List<ServerPlayer> participants = participants(level);
        if (state.phase() == BroodEncounterState.Phase.SEALED) {
            Vec3 mouth = Vec3.atCenterOf(womb.getBlockPos()).add(0, 0.5, 0);
            for (ServerPlayer player : participants) {
                if (player.distanceToSqr(mouth) > 36) {
                    continue;
                }
                var sight = level.clip(new net.minecraft.world.level.ClipContext(player.getEyePosition(), mouth,
                        net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
                boolean visible = sight.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                        || sight.getBlockPos().equals(womb.getBlockPos()) || sight.getBlockPos().equals(womb.getBlockPos().above());
                if (visible) {
                    wake(level);
                    break;
                }
            }
            return;
        }
        if (state.phase() == BroodEncounterState.Phase.CLEARED) {
            womb.completeEncounter(level);
            return;
        }
        if (!active()) {
            return;
        }
        if (participants.isEmpty()) {
            if (state.abandonedSince() < 0) {
                state.abandonedSince(now);
                changed();
            } else if (now - state.abandonedSince() >= 1200) {
                reset(level);
            }
            return;
        }
        if (state.abandonedSince() >= 0) {
            state.abandonedSince(-1);
            changed();
        }
        for (ServerPlayer player : participants) {
            if (state.addFighter(player.getUUID())) {
                changed();
            }
        }
        if (state.queuedPosition() != null) {
            var at = state.queuedPosition();
            level.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE,
                    at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 5, 0.35, 0.15, 0.35, 0);
        }
        if (now < state.nextBirth()) {
            return;
        }
        if (state.phase() == BroodEncounterState.Phase.WAKING) {
            state.phase(BroodEncounterState.Phase.DEFENDERS);
            samplePressure(participants);
            changed();
        }
        reconcileLoadedEntities(level);
        if (state.phase() == BroodEncounterState.Phase.FINISHER) {
            if (state.defeated(requiredCount)) {
                state.phase(BroodEncounterState.Phase.CLEARED);
                changed();
            } else if (!state.hasRequiredSlot(requiredCount)) {
                spawnRequired(level, profile.finisher(), requiredCount, participants.getFirst());
            }
            return;
        }
        if (state.phase() == BroodEncounterState.Phase.RUPTURING) {
            if (spawnRequired(level, profile.finisher(), requiredCount, participants.getFirst())) {
                state.phase(BroodEncounterState.Phase.FINISHER);
                changed();
            }
            return;
        }
        if (state.phase() != BroodEncounterState.Phase.DEFENDERS) {
            return;
        }
        eatFood(level);
        if (state.pendingAlarm() > 0 && (state.reportedAntenna() == null
                || !level.hasChunkAt(state.reportedAntenna())
                || !(level.getBlockState(state.reportedAntenna()).getBlock() instanceof com.craisinlord.antarchy.content.block.AntennaeBlock))) {
            state.cancelAlarm();
            changed();
        }
        if (state.pendingBonus() > 0 && aliveCount() < Math.min(8, profile.aliveLimit() + Math.max(0, participants.size() - 1) * 2)) {
            if (spawnRequired(level, profile.groups().get(state.group()).getFirst(), -1, participants.getFirst())) {
                state.deliveredBonus();
                changed();
            }
            return;
        }
        int offset = 0;
        for (int group = 0; group < state.group(); group++) {
            offset += profile.groups().get(group).size();
        }
        List<net.minecraft.resources.Identifier> members = profile.groups().get(state.group());
        boolean complete = true;
        for (int i = 0; i < members.size(); i++) {
            int slot = offset + i;
            if (state.defeated(slot)) {
                continue;
            }
            complete = false;
            if (!state.hasRequiredSlot(slot) && aliveCount() < Math.min(8, profile.aliveLimit() + Math.max(0, participants.size() - 1) * 2)) {
                var selected = members.get(i);
                if (i == members.size() - 1 && state.groupPressure() >= 33) {
                    String wanted = state.groupPressure() >= 66 ? "spit_bug" : "springbug";
                    selected = profile.groups().stream().flatMap(List::stream).filter(type -> type.getPath().equals(wanted))
                            .findFirst().orElse(selected);
                }
                spawnRequired(level, selected, slot, participants.getFirst());
                return;
            }
        }
        for (int k = 0; k < state.extra(); k++) {
            int slot = BroodEncounterState.extraSlot(state.group(), k);
            if (state.defeated(slot)) {
                continue;
            }
            complete = false;
            if (!state.hasRequiredSlot(slot) && aliveCount() < Math.min(8, profile.aliveLimit() + Math.max(0, participants.size() - 1) * 2)) {
                spawnRequired(level, members.get(k % members.size()), slot, participants.getFirst());
                return;
            }
        }
        if (complete) {
            attention(level, 10);
            if (state.group() + 1 == profile.groups().size()) {
                state.phase(BroodEncounterState.Phase.RUPTURING);
                state.nextBirth(now + 20);
            } else {
                if (now - state.lastAlarm() <= 200 && state.reportedAntenna() != null
                        && level.hasChunkAt(state.reportedAntenna())
                        && level.getBlockState(state.reportedAntenna()).getBlock() instanceof com.craisinlord.antarchy.content.block.AntennaeBlock) {
                    state.claimAlarmBirth();
                }
                state.group(state.group() + 1);
                samplePressure(participants);
                state.nextBirth(now);
            }
            changed();
        }
    }

    private void samplePressure(List<ServerPlayer> players) {
        state.groupPressure(players.stream().mapToInt(com.craisinlord.antarchy.content.horde.CavarynHordeManager::getHordeLevel).max().orElse(0));
        state.extra(Math.min(MAX_EXTRA_PER_GROUP, players.size() - 1));
    }

    private void eatFood(ServerLevel level) {
        if (state.foodConsumed() >= 4) {
            return;
        }
        var mouth = new net.minecraft.world.phys.AABB(womb.getBlockPos()).expandTowards(0, 1, 0).inflate(0.35, 0, 0.35);
        for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, mouth,
                net.minecraft.world.entity.Entity::isAlive)) {
            if (!com.craisinlord.antarchy.content.brood.BroodFood.accepts(item.getItem())) {
                continue;
            }
            if (state.consumeFood()) {
                item.getItem().shrink(1);
                if (item.getItem().isEmpty()) {
                    item.discard();
                }
                state.armFoodBirth();
                level.playSound(null, womb.getBlockPos(), com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_GULP.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.4F, 0.8F);
                var pos = womb.getBlockPos();
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.DRIPPING_HONEY,
                        pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 5, 0.2, 0.25, 0.2, 0);
                changed();
                break;
            }
        }
    }

    private void reconcileLoadedEntities(ServerLevel level) {
        BroodEncounterManager manager = BroodEncounterManager.get(level);
        for (UUID extra : state.bonus()) {
            if (manager.confirmedDead(extra, state.id())) {
                state.recordDeath(extra);
                manager.forget(extra);
                changed();
            }
        }
        for (Map.Entry<UUID, Integer> entry : state.required().entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            if (manager.confirmedDead(entry.getKey(), state.id())
                    || entity instanceof net.minecraft.world.entity.LivingEntity living && living.isDeadOrDying()) {
                death(entry.getKey());
                manager.forget(entry.getKey());
            }
        }
    }

    private boolean spawnRequired(ServerLevel level, net.minecraft.resources.Identifier type, int slot, ServerPlayer target) {
        Entity created = BuiltInRegistries.ENTITY_TYPE.getOptional(type).map(entityType -> entityType.create(level, EntitySpawnReason.LOAD)).orElse(null);
        if (!(created instanceof Mob mob)) {
            state.nextBirth(level.getGameTime() + 100);
            return false;
        }
        BlockPos origin = womb.getBlockPos();
        boolean mouthBirth = slot < 0 && state.pendingBonus() > state.pendingAlarm();
        for (int attempt = 0; attempt < 18; attempt++) {
            BlockPos candidate = profile.entrances().isEmpty()
                    ? origin.offset(level.getRandom().nextInt(9) - 4, 0, level.getRandom().nextInt(9) - 4)
                    : worldPosition(profile.entrances().get(level.getRandom().nextInt(profile.entrances().size())));
            if (mouthBirth && attempt < 6) {
                var facing = womb.getBlockState().getValue(com.craisinlord.antarchy.content.block.BroodWombBlock.FACING);
                candidate = origin.relative(facing, 1 + attempt / 3).relative(facing.getClockWise(), attempt % 3 - 1);
            }
            if (state.queuedPosition() != null && state.queuedSlot() == slot && type.equals(state.queuedType())) {
                candidate = state.queuedPosition();
            }
            if (!level.hasChunkAt(candidate)) {
                continue;
            }
            mob.snapTo(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5,
                    level.getRandom().nextFloat() * 360, 0);
            if (!level.noCollision(mob) || !level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), net.minecraft.core.Direction.UP)) {
                state.clearBirth();
                continue;
            }
            if (state.queuedPosition() == null || state.queuedSlot() != slot || !type.equals(state.queuedType())) {
                state.queueBirth(type, slot, candidate, level.getGameTime() + 40);
                level.playSound(null, candidate, com.craisinlord.antarchy.content.AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get(),
                        net.minecraft.sounds.SoundSource.BLOCKS, 0.55F, 1.0F);
                changed();
                return false;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(candidate), EntitySpawnReason.TRIGGERED, null);
            mob.setPersistenceRequired();
            mob.setTarget(target);
            if (level.addFreshEntity(mob)) {
                if (slot < 0) {
                    state.trackBonus(mob.getUUID());
                } else {
                    state.trackRequired(mob.getUUID(), slot);
                }
                BroodEncounterManager.get(level).track(mob.getUUID(), state.id(), origin, candidate);
                state.clearBirth();
                state.nextBirth(level.getGameTime());
                changed();
                return true;
            }
        }
        state.nextBirth(level.getGameTime() + 100);
        changed();
        return false;
    }

    private int aliveCount() {
        return state.aliveCount();
    }

    private List<ServerPlayer> participants(ServerLevel level) {
        BlockPos pos = womb.getBlockPos();
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()
                && worldBounds().contains(player.position())).toList();
    }

    public void attention(ServerLevel level, int amount) {
        for (ServerPlayer player : participants(level)) {
            com.craisinlord.antarchy.content.horde.CavarynHordeManager.changeBroodAttention(player, amount);
        }
    }

    public void finish(ServerLevel level, boolean success) {
        for (ServerPlayer player : participants(level)) {
            if (success) {
                com.craisinlord.antarchy.content.horde.CavarynHordeManager.changeBroodAttention(player, -25);
            }
            BroodEncounterManager.get(level).relief(player.getUUID(), level.getGameTime() + (success ? 600 : 200));
        }
    }

    public void cooldown(ServerLevel level) {
        var manager = BroodEncounterManager.get(level);
        for (UUID entity : state.required().keySet()) {
            retire(level, manager, entity);
        }
        for (UUID entity : state.bonus()) {
            retire(level, manager, entity);
        }
        state = new BroodEncounterState();
        state.phase(BroodEncounterState.Phase.COOLDOWN);
        state.cooldownUntil(level.getGameTime() + COOLDOWN_TICKS);
        changed();
    }

    private static boolean canSpawn(ServerLevel level) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().get(GameRules.SPAWN_MOBS);
    }

    private void reset(ServerLevel level) {
        var manager = BroodEncounterManager.get(level);
        for (UUID entity : state.required().keySet()) {
            retire(level, manager, entity);
        }
        for (UUID entity : state.bonus()) {
            retire(level, manager, entity);
        }
        state = new BroodEncounterState();
        changed();
    }

    private static void retire(ServerLevel level, BroodEncounterManager manager, UUID id) {
        Entity owned = level.getEntity(id);
        if (owned != null) {
            owned.discard();
            manager.forget(id);
        } else {
            manager.retire(id);
        }
    }

    private void sound(ServerLevel level, net.minecraft.sounds.SoundEvent sound) {
        level.playSound(null, womb.getBlockPos(), sound, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    private void changed() {
        womb.setChanged();
        if (womb.getLevel() instanceof ServerLevel level) {
            level.sendBlockUpdated(womb.getBlockPos(), womb.getBlockState(), womb.getBlockState(), 2);
        }
    }
}
