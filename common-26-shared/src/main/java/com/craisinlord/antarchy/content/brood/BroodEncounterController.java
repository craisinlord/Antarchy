package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.block.BroodWombBlock;
import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BroodEncounterController {
    private static final int COOLDOWN_TICKS = 20 * 60 * 30;
    private static final int MAX_EXTRA_PER_GROUP = 3;
    private static final double STIR_RANGE = 12;
    private static final double WAKE_RANGE = 8;
    private static final int STIR_INTERVAL = 60;
    private static final int FALLBACK_REACH = 10;
    private static final int FALLBACK_HEIGHT = 3;
    private final BroodWombBlockEntity womb;
    private final BroodEncounterProfile profile;
    private final int requiredCount;
    private BroodEncounterState state;
    private long nextStir;
    private AABB cachedBounds;
    private Rotation cachedRotation;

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

    public Rotation rotation() {
        var facing = womb.getBlockState().getValue(BroodWombBlock.FACING);
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public AABB worldBounds() {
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
        sound(level, AntarchySoundEvents.BROOD_WOMB_WAKE.get());
        state.phase(BroodEncounterState.Phase.WAKING);
        state.nextBirth(level.getGameTime());
        changed();
        womb.animateWake();
        return true;
    }

    public boolean death(UUID entity) {
        boolean advanced = state.recordDeath(entity);
        if (advanced) {
            changed();
        }
        return advanced;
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
            if (now >= state.cooldownUntil() && womb.idle()) {
                state.phase(BroodEncounterState.Phase.SEALED);
                sound(level, AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get());
                changed();
            }
            return;
        }
        List<ServerPlayer> participants = participants(level);
        if (state.phase() == BroodEncounterState.Phase.SEALED) {
            watch(level, participants, now);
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
                state.clearBirth();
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
            labour(level, now - (state.nextBirth() - BroodBirth.TOTAL_TICKS));
        }
        if (now < state.nextBirth()) {
            return;
        }
        if (state.phase() == BroodEncounterState.Phase.WAKING) {
            state.phase(BroodEncounterState.Phase.DEFENDERS);
            scaleToPlayers(participants);
            changed();
        }
        reconcileLoadedEntities(level);
        if (state.phase() == BroodEncounterState.Phase.FINISHER) {
            if (hatchEgg(level, participants)) {
                return;
            }
            if (!state.defeated(requiredCount)) {
                if (!state.hasRequiredSlot(requiredCount)) {
                    spawnRequired(level, profile.finisher(), requiredCount, participants.getFirst());
                }
            } else if (state.bonusDefeated()) {
                state.phase(BroodEncounterState.Phase.CLEARED);
                changed();
                womb.animateReward();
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
        if (hatchEgg(level, participants)) {
            return;
        }
        int offset = 0;
        for (int group = 0; group < state.group(); group++) {
            offset += profile.groups().get(group).size();
        }
        List<Identifier> members = profile.groups().get(state.group());
        boolean complete = true;
        for (int i = 0; i < members.size(); i++) {
            int slot = offset + i;
            if (state.defeated(slot)) {
                continue;
            }
            complete = false;
            if (!state.hasRequiredSlot(slot) && roomForMore(participants)) {
                spawnRequired(level, members.get(i), slot, participants.getFirst());
                return;
            }
        }
        for (int k = 0; k < state.extra(); k++) {
            int slot = BroodEncounterState.extraSlot(state.group(), k);
            if (state.defeated(slot)) {
                continue;
            }
            complete = false;
            if (!state.hasRequiredSlot(slot) && roomForMore(participants)) {
                spawnRequired(level, members.get(k % members.size()), slot, participants.getFirst());
                return;
            }
        }
        if (complete) {
            state.hatchEggs();
            if (state.group() + 1 == profile.groups().size()) {
                state.phase(BroodEncounterState.Phase.RUPTURING);
                state.nextBirth(now + 20);
            } else {
                state.group(state.group() + 1);
                scaleToPlayers(participants);
                state.nextBirth(now);
            }
            changed();
            womb.animateWaveCleared();
        }
    }

    private void watch(ServerLevel level, List<ServerPlayer> participants, long now) {
        Vec3 mouth = Vec3.atCenterOf(womb.getBlockPos()).add(0, 0.5, 0);
        boolean near = false;
        for (ServerPlayer player : participants) {
            double distance = player.distanceToSqr(mouth);
            if (distance > STIR_RANGE * STIR_RANGE) {
                continue;
            }
            near = true;
            if (distance <= WAKE_RANGE * WAKE_RANGE && canSee(level, player, mouth)) {
                wake(level);
                return;
            }
        }
        if (near && now >= nextStir) {
            nextStir = now + STIR_INTERVAL;
            womb.stir(level);
        }
    }

    private void labour(ServerLevel level, long age) {
        boolean fromEgg = state.queuedSlot() < 0;
        if (age == BroodBirth.MOUTH_OPENS && !fromEgg) {
            womb.animateReward();
        }
        if (age != BroodBirth.GROW_TICKS) {
            return;
        }
        Vec3 exit = BroodBirth.mouth(womb.getBlockPos());
        if (fromEgg) {
            womb.flinch();
            exit = Vec3.atLowerCornerOf(womb.getBlockPos())
                    .add(BroodBirth.eggAt(state.visibleEggs(), womb.getBlockState().getValue(BroodWombBlock.FACING)));
        }
        BroodVfx.hatch(level, exit);
        level.playSound(null, womb.getBlockPos(), AntarchySoundEvents.BROOD_WOMB_RUPTURE.get(), SoundSource.BLOCKS, 0.8F, 1.15F);
    }

    private boolean canSee(ServerLevel level, Entity viewer, Vec3 mouth) {
        return clearToMouth(level, viewer, viewer.getEyePosition(), mouth);
    }

    private boolean canLand(ServerLevel level, Entity bug, BlockPos at) {
        return clearToMouth(level, bug, Vec3.atCenterOf(at), Vec3.atCenterOf(womb.getBlockPos()).add(0, 0.5, 0));
    }

    private boolean clearToMouth(ServerLevel level, Entity viewer, Vec3 from, Vec3 mouth) {
        var sight = level.clip(new ClipContext(from, mouth,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        return sight.getType() == HitResult.Type.MISS
                || sight.getBlockPos().equals(womb.getBlockPos()) || sight.getBlockPos().equals(womb.getBlockPos().above());
    }

    private boolean roomForMore(List<ServerPlayer> participants) {
        return state.aliveCount() < Math.min(8, profile.aliveLimit() + Math.max(0, participants.size() - 1) * 2);
    }

    private boolean hatchEgg(ServerLevel level, List<ServerPlayer> participants) {
        if (state.pendingBonus() == 0 || !roomForMore(participants)) {
            return false;
        }
        if (spawnRequired(level, profile.groups().get(state.group()).getFirst(), -1, participants.getFirst())) {
            state.deliveredBonus();
            changed();
        }
        return true;
    }

    private void scaleToPlayers(List<ServerPlayer> players) {
        state.extra(Math.min(MAX_EXTRA_PER_GROUP, players.size() - 1));
    }

    private void eatFood(ServerLevel level) {
        if (state.foodConsumed() >= BroodEncounterState.MAX_FOOD) {
            return;
        }
        var mouth = new AABB(womb.getBlockPos()).expandTowards(0, 1, 0).inflate(0.35, 0, 0.35);
        for (var item : level.getEntitiesOfClass(ItemEntity.class, mouth,
                entity -> entity.isAlive() && !BroodWombBlockEntity.isReward(entity))) {
            if (!BroodFood.accepts(item.getItem())) {
                continue;
            }
            if (state.consumeFood()) {
                item.getItem().shrink(1);
                if (item.getItem().isEmpty()) {
                    item.discard();
                }
                level.playSound(null, womb.getBlockPos(), AntarchySoundEvents.BROOD_WOMB_GULP.get(), SoundSource.BLOCKS, 1.4F, 0.8F);
                var pos = womb.getBlockPos();
                level.sendParticles(ParticleTypes.DRIPPING_HONEY,
                        pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 5, 0.2, 0.25, 0.2, 0);
                changed();
                break;
            }
        }
    }

    private void reconcileLoadedEntities(ServerLevel level) {
        BroodEncounterManager manager = BroodEncounterManager.get(level);
        for (UUID extra : state.bonus()) {
            if (gone(level, manager, extra) || manager.confirmedDead(extra, state.id())) {
                state.recordDeath(extra);
                manager.forget(extra);
                changed();
            }
        }
        for (Map.Entry<UUID, Integer> entry : state.required().entrySet()) {
            Entity entity = level.getEntity(entry.getKey());
            if (manager.confirmedDead(entry.getKey(), state.id())
                    || entity instanceof LivingEntity living && living.isDeadOrDying()) {
                death(entry.getKey());
                manager.forget(entry.getKey());
            } else if (gone(level, manager, entry.getKey())) {
                state.release(entry.getKey());
                manager.forget(entry.getKey());
                changed();
            }
        }
    }

    private static boolean gone(ServerLevel level, BroodEncounterManager manager, UUID id) {
        Entity entity = level.getEntity(id);
        if (entity != null) {
            manager.seen(id, entity.blockPosition());
            return false;
        }
        return manager.vanished(level, id);
    }

    private boolean spawnRequired(ServerLevel level, Identifier type, int slot, ServerPlayer target) {
        Entity created = BuiltInRegistries.ENTITY_TYPE.getOptional(type).map(entityType -> entityType.create(level, EntitySpawnReason.LOAD)).orElse(null);
        if (!(created instanceof Mob mob)) {
            state.nextBirth(level.getGameTime() + 100);
            return false;
        }
        BlockPos origin = womb.getBlockPos();
        boolean mouthBirth = slot < 0 && state.pendingBonus() > 0;
        for (int attempt = 0; attempt < 18; attempt++) {
            BlockPos candidate = profile.entrances().isEmpty()
                    ? origin.offset(level.getRandom().nextInt(9) - 4, 0, level.getRandom().nextInt(9) - 4)
                    : worldPosition(profile.entrances().get(level.getRandom().nextInt(profile.entrances().size())));
            if (mouthBirth && attempt < 6) {
                var facing = womb.getBlockState().getValue(BroodWombBlock.FACING);
                candidate = origin.relative(facing, 1 + attempt / 3).relative(facing.getClockWise(), attempt % 3 - 1);
            }
            boolean due = state.queuedPosition() != null && state.queuedSlot() == slot && type.equals(state.queuedType());
            if (due) {
                candidate = state.queuedPosition();
            }
            if (!level.hasChunkAt(candidate)) {
                continue;
            }
            mob.snapTo(candidate.getX() + 0.5, candidate.getY(), candidate.getZ() + 0.5,
                    BroodBirth.yawTo(candidate.getX() - origin.getX(), candidate.getZ() - origin.getZ()), 0);
            if (!level.noCollision(mob) || !due && !canLand(level, mob, candidate) || !level.getBlockState(candidate.below()).isFaceSturdy(level, candidate.below(), Direction.UP)) {
                state.clearBirth();
                continue;
            }
            if (!due) {
                announceBirth(level, type, slot, candidate);
                return false;
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(candidate), EntitySpawnReason.TRIGGERED, null);
            mob.setYBodyRot(mob.getYRot());
            mob.setYHeadRot(mob.getYRot());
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
        BlockPos open = openFloor(level, mob);
        if (open != null) {
            announceBirth(level, type, slot, open);
            return false;
        }
        state.nextBirth(level.getGameTime() + 100);
        changed();
        return false;
    }

    private void announceBirth(ServerLevel level, Identifier type, int slot, BlockPos at) {
        state.queueBirth(type, slot, at, level.getGameTime() + BroodBirth.TOTAL_TICKS);
        womb.flinch();
        level.playSound(null, womb.getBlockPos(), AntarchySoundEvents.BROOD_WOMB_THRESHOLD.get(),
                SoundSource.BLOCKS, 0.55F, 1.0F);
        changed();
    }

    private BlockPos openFloor(ServerLevel level, Mob mob) {
        BlockPos origin = womb.getBlockPos();
        BlockPos hidden = null;
        List<BlockPos> nearest = BlockPos.betweenClosedStream(origin.offset(-FALLBACK_REACH, -FALLBACK_HEIGHT, -FALLBACK_REACH),
                        origin.offset(FALLBACK_REACH, FALLBACK_HEIGHT, FALLBACK_REACH))
                .map(BlockPos::immutable)
                .sorted(Comparator.comparingInt(at -> at.distManhattan(origin)))
                .toList();
        for (BlockPos at : nearest) {
            Vec3 feet = Vec3.atBottomCenterOf(at);
            if (!level.hasChunkAt(at) || !worldBounds().contains(feet)
                    || level.getBlockState(at).isCollisionShapeFullBlock(level, at) || !level.getFluidState(at).isEmpty()
                    || !level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)) {
                continue;
            }
            mob.snapTo(feet.x, feet.y, feet.z, 0, 0);
            if (!level.noCollision(mob)) {
                continue;
            }
            if (canLand(level, mob, at)) {
                return at.immutable();
            }
            if (hidden == null) {
                hidden = at.immutable();
            }
        }
        return hidden;
    }

    private List<ServerPlayer> participants(ServerLevel level) {
        BlockPos pos = womb.getBlockPos();
        return level.players().stream().filter(player -> player.isAlive() && !player.isSpectator() && !player.isCreative()
                && worldBounds().contains(player.position())).toList();
    }

    public void finish(ServerLevel level) {
        for (ServerPlayer player : participants(level)) {
            BroodEncounterManager.get(level).relief(player.getUUID(), level.getGameTime() + 600);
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

    private void sound(ServerLevel level, SoundEvent sound) {
        level.playSound(null, womb.getBlockPos(), sound, SoundSource.BLOCKS, 0.8F, 1.0F);
    }

    private void changed() {
        womb.setChanged();
        if (womb.getLevel() instanceof ServerLevel level) {
            level.sendBlockUpdated(womb.getBlockPos(), womb.getBlockState(), womb.getBlockState(), 2);
        }
    }
}
