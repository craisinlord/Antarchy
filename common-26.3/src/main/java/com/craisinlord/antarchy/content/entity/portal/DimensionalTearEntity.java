package com.craisinlord.antarchy.content.entity.portal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.AntarchyTags;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.queen.QueenHeadEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.anthology.gravity.GravityApi;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class DimensionalTearEntity extends Entity implements GeoEntity, GlimmerEcho {
    public enum TearState {
        NORMAL,
        UNSTABLE,
        LUCID,
        COLLAPSING,
        OPENING
    }

    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(DimensionalTearEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(DimensionalTearEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation ACTIVE_IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CALM_IDLE_ANIM = RawAnimation.begin().thenLoop("idle2");
    private static final RawAnimation OPENING_ANIM = RawAnimation.begin().thenPlay("opening").thenLoop("idle2");
    private static final RawAnimation CLOSING_ANIM = RawAnimation.begin().thenPlayAndHold("closing");
    private static final int DEFAULT_LIFETIME_TICKS = 20 * 60 * 20;
    private static final int OPENING_ANIMATION_TICKS = 20;
    private static final int MANTICORE_EMERGENCE_TICKS = OPENING_ANIMATION_TICKS + 20;
    private static final int CLOSING_ANIMATION_TICKS = 10;
    private static final int EVENT_WARNING_TICKS = 80;
    private static final int TELEPORT_COOLDOWN_TICKS = 60;
    private static final double PORTAL_RADIUS = 1.35D;
    private static final double EXIT_OFFSET = 2.4D;
    private static final Map<UUID, Long> TELEPORT_COOLDOWNS = new HashMap<>();
    private static long lastTeleportCooldownCleanupTick = -TELEPORT_COOLDOWN_TICKS * 4L;
    private static final Map<UUID, Set<UUID>> QUEEN_TEAR_IDS = new HashMap<>();

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private UUID linkedTearId;
    @Nullable
    private DimensionalTearEntity linkedTear;
    private Vec3 linkedFallbackPos = Vec3.ZERO;
    private int ageTicks;
    private int lifetimeTicks = DEFAULT_LIFETIME_TICKS;
    private int eventTicks;
    private int nextEventTicks;
    private TearState pendingEvent = TearState.NORMAL;
    @Nullable
    private UUID queenOwnerId;
    private int queenManticoreCount;
    private boolean queenManticoreSpawned;
    @Nullable
    private UUID staffOwnerId;
    private int staffManticoreCount;
    private boolean staffManticoreSpawned;
    private boolean gauntletVisualOnly;

    public DimensionalTearEntity(EntityType<? extends DimensionalTearEntity> entityType, Level level) {
        super(entityType, level);
        this.setPermanentlyInvulnerable(true);
        this.noPhysics = true;
    }

    public static DimensionalTearEntity create(ServerLevel level, Vec3 pos, float yaw, int lifetimeTicks) {
        DimensionalTearEntity tear = new DimensionalTearEntity(AntarchyObjects.DIMENSIONAL_TEAR.get(), level);
        tear.snapTo(pos.x, pos.y, pos.z, yaw, 0.0F);
        tear.lifetimeTicks = lifetimeTicks;
        tear.nextEventTicks = tear.randomEventDelay();
        return tear;
    }

    public static DimensionalTearEntity createQueenManticoreTear(ServerLevel level, Vec3 pos, float yaw,
                                                                  int lifetimeTicks, UUID queenId, int count) {
        DimensionalTearEntity tear = create(level, pos, yaw, lifetimeTicks);
        tear.queenOwnerId = queenId;
        tear.queenManticoreCount = Math.max(0, count);
        QUEEN_TEAR_IDS.computeIfAbsent(queenId, ignored -> new HashSet<>()).add(tear.getUUID());
        return tear;
    }

    public static DimensionalTearEntity createStaffSummonTear(ServerLevel level, Vec3 pos, float yaw,
                                                               int lifetimeTicks, UUID playerId, int count) {
        DimensionalTearEntity tear = create(level, pos, yaw, lifetimeTicks);
        tear.staffOwnerId = playerId;
        tear.staffManticoreCount = Math.max(1, count);
        return tear;
    }

    public void linkTo(DimensionalTearEntity other) {
        this.linkedTearId = other.getUUID();
        this.linkedFallbackPos = other.position();
        this.linkedTear = other;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, TearState.NORMAL.ordinal());
        builder.define(GLIMMER_ECHO, false);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.tickClientParticles();
            return;
        }

        this.ageTicks++;
        cleanupTeleportCooldowns(this.level().getGameTime());
        if (this.ageTicks == 1) {
            this.level().playSound(null, this.blockPosition(), AntarchySoundEvents.DIMENSIONAL_TEAR_OPEN.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
        }
        if (this.ageTicks < OPENING_ANIMATION_TICKS) {
            this.setTearState(TearState.OPENING);
        } else if (this.ageTicks >= this.lifetimeTicks - CLOSING_ANIMATION_TICKS) {
            if (this.ageTicks == this.lifetimeTicks - CLOSING_ANIMATION_TICKS) {
                this.level().playSound(null, this.blockPosition(), AntarchySoundEvents.DIMENSIONAL_TEAR_CLOSE.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
            }
            this.setTearState(TearState.COLLAPSING);
        } else if (this.getTearState() == TearState.OPENING || this.getTearState() == TearState.COLLAPSING) {
            this.setTearState(TearState.NORMAL);
        }
        if (this.ageTicks >= this.lifetimeTicks) {
            if (this.gauntletVisualOnly) {
                this.discard();
            } else {
                this.removeLinkedPair();
            }
            return;
        }

        if (this.gauntletVisualOnly) {
            return;
        }

        if (this.queenOwnerId != null && this.ageTicks == MANTICORE_EMERGENCE_TICKS) {
            this.spawnQueenManticores((ServerLevel) this.level());
        }

        if (this.staffOwnerId != null && this.ageTicks == MANTICORE_EMERGENCE_TICKS) {
            this.spawnStaffManticores((ServerLevel) this.level());
        }

        DimensionalTearEntity linked = this.findLinkedTear();
        if (linked == null || !linked.isAlive()) {
            this.discard();
            return;
        }

        if (this.staffOwnerId == null && this.ageTicks >= OPENING_ANIMATION_TICKS) {
            this.tickMobEvent((ServerLevel) this.level());
            this.tickTeleport(linked);
        }
    }

    private void tickMobEvent(ServerLevel level) {
        TearState state = this.getTearState();
        if (state == TearState.OPENING || state == TearState.COLLAPSING || level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        if (this.eventTicks > 0) {
            this.eventTicks--;
            if (this.eventTicks == 1) {
                this.spawnEmergence(level, this.pendingEvent);
                this.pendingEvent = TearState.NORMAL;
                this.setTearState(TearState.NORMAL);
                this.nextEventTicks = this.randomEventDelay();
            }
            return;
        }

        if (this.nextEventTicks > 0) {
            this.nextEventTicks--;
            return;
        }

        this.pendingEvent = this.random.nextFloat() < AntarchySettings.dimensionalTearLucidEventChance()
                ? TearState.LUCID
                : TearState.UNSTABLE;
        this.eventTicks = EVENT_WARNING_TICKS;
        this.setTearState(this.pendingEvent);
        level.playSound(null, this.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.HOSTILE, 0.85F, this.pendingEvent == TearState.LUCID ? 1.35F : 0.65F);
    }

    private void spawnEmergence(ServerLevel level, TearState eventState) {
        Vec3 exitPos = this.exitPosition();
        TagKey<EntityType<?>> spawnTag = eventState == TearState.LUCID
                ? AntarchyTags.Entities.DIMENSIONAL_TEAR_COMMON_SPAWNS
                : AntarchyTags.Entities.DIMENSIONAL_TEAR_RARE_SPAWNS;
        Mob mob = this.createTaggedMob(level, spawnTag);
        if (mob == null || !level.noCollision(mob, mob.getType().getDimensions().makeBoundingBox(exitPos))) {
            return;
        }

        mob.snapTo(exitPos.x, exitPos.y, exitPos.z, this.getYRot(), 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(exitPos)), EntitySpawnReason.MOB_SUMMONED, null);
        mob.setDeltaMovement(this.getViewVector(1.0F).scale(0.35D).add(0.0D, 0.08D, 0.0D));
        mob.setNoGravity(true);
        level.addFreshEntity(mob);
        level.playSound(null, this.blockPosition(), AntarchySoundEvents.DIMENSIONAL_TEAR_CREATURE_LEAVES.get(), SoundSource.HOSTILE, 0.75F, eventState == TearState.LUCID ? 1.15F : 0.9F);
    }

    private void spawnQueenManticores(ServerLevel level) {
        if (this.queenManticoreSpawned) {
            return;
        }
        this.queenManticoreSpawned = true;
        Entity owner = level.getEntity(this.queenOwnerId);
        if (!(owner instanceof QueenEntity queen) || !queen.isAlive()) {
            return;
        }
        LivingEntity target = queen.getTarget();
        double up = queen.sideAt(this.getY());
        for (int i = 0; i < this.queenManticoreCount; i++) {
            if (ManticoreEntity.countSummonedBy(level, queen.getUUID()) >= queen.manticoreCap()) {
                break;
            }
            ManticoreEntity manticore = AntarchyObjects.MANTICORE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (manticore == null) {
                break;
            }
            Vec3 exit = this.exitPosition().add(0.0D, (0.8D + i * 0.35D) * up, 0.0D);
            manticore.snapTo(exit.x, exit.y, exit.z, this.getYRot(), 0.0F);
            if (up < 0.0D) {
                QueenEntity.hangFromCeiling(manticore);
            }
            AABB body = manticore.getType().getDimensions().makeBoundingBox(exit);
            if (up < 0.0D) {
                body = body.move(0.0D, -body.getYsize(), 0.0D);
            }
            if (!level.noCollision(manticore, body)) {
                manticore.discard();
                continue;
            }
            manticore.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(exit)), EntitySpawnReason.MOB_SUMMONED, null);
            manticore.markQueenSummoned(queen.getUUID());
            GlimmerEchoes.markSummon(queen, manticore);
            if (target != null && target.isAlive()) {
                manticore.setTarget(target);
            }
            GravityApi.setWorldVelocity(manticore, this.getViewVector(1.0F).scale(0.7D).add(0.0D, 0.18D * up, 0.0D));
            manticore.setNoGravity(false);
            level.addFreshEntity(manticore);
        }
    }

    private void spawnStaffManticores(ServerLevel level) {
        if (this.staffManticoreSpawned) {
            return;
        }
        this.staffManticoreSpawned = true;
        Entity owner = level.getEntity(this.staffOwnerId);
        if (!(owner instanceof Player player) || !player.isAlive()) {
            return;
        }
        for (int i = 0; i < this.staffManticoreCount; i++) {
            ManticoreEntity manticore = AntarchyObjects.MANTICORE.get().create(level, EntitySpawnReason.MOB_SUMMONED);
            if (manticore == null) {
                continue;
            }
            Vec3 exit = this.exitPosition().add(0.0D, 0.8D + i * 0.35D, 0.0D);
            manticore.snapTo(exit.x, exit.y, exit.z, this.getYRot(), 0.0F);
            if (!level.noCollision(manticore)) {
                manticore.discard();
                continue;
            }
            manticore.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(exit)), EntitySpawnReason.MOB_SUMMONED, null);
            manticore.markPlayerSummoned(player.getUUID());
            if (player.getLastHurtMob() != null && player.getLastHurtMob().isAlive()) {
                manticore.setTarget(player.getLastHurtMob());
            }
            manticore.setDeltaMovement(this.getViewVector(1.0F).scale(0.7D).add(0.0D, 0.18D, 0.0D));
            manticore.setNoGravity(false);
            level.addFreshEntity(manticore);
        }
    }

    public static void discardQueenOwnedTears(ServerLevel level, UUID queenId) {
        Set<UUID> tearIds = QUEEN_TEAR_IDS.remove(queenId);
        if (tearIds == null) {
            return;
        }
        for (UUID tearId : tearIds) {
            Entity entity = level.getEntity(tearId);
            if (entity instanceof DimensionalTearEntity tear) {
                tear.discard();
            }
        }
    }

    @Nullable
    private Mob createTaggedMob(ServerLevel level, TagKey<EntityType<?>> tag) {
        return BuiltInRegistries.ENTITY_TYPE.get(tag)
                .flatMap((HolderSet.Named<EntityType<?>> entityTypes) -> entityTypes.getRandomElement(this.random))
                .map(Holder::value)
                .map(entityType -> entityType.create(level, EntitySpawnReason.MOB_SUMMONED))
                .filter(entity -> entity instanceof Mob)
                .map(entity -> (Mob) entity)
                .orElse(null);
    }

    private void tickTeleport(DimensionalTearEntity linked) {
        AABB area = this.getBoundingBox().inflate(PORTAL_RADIUS);
        List<Entity> entities = this.level().getEntities(this, area, this::canTeleportEntity);
        for (Entity entity : entities) {
            teleportEntity(entity, linked);
        }
    }

    private boolean canTeleportEntity(Entity entity) {
        if (!entity.isAlive() || entity instanceof DimensionalTearEntity || entity.isPassenger() || entity.isVehicle()) {
            return false;
        }
        if (this.queenOwnerId != null && (entity instanceof QueenEntity || entity instanceof QueenHeadEntity)) {
            return false;
        }
        UUID uuid = entity.getUUID();
        long gameTime = this.level().getGameTime();
        long cooldownUntil = TELEPORT_COOLDOWNS.getOrDefault(uuid, 0L);
        if (!isCoolingDown(cooldownUntil, gameTime)) {
            TELEPORT_COOLDOWNS.remove(uuid);
            return true;
        }
        return false;
    }

    private void teleportEntity(Entity entity, DimensionalTearEntity destination) {
        Vec3 motion = entity.getDeltaMovement();
        Vec3 exitPos = destination.exitPosition();
        TELEPORT_COOLDOWNS.put(entity.getUUID(), this.level().getGameTime() + TELEPORT_COOLDOWN_TICKS);

        if (entity instanceof ServerPlayer player && destination.level() instanceof ServerLevel serverLevel) {
            player.teleportTo(serverLevel, exitPos.x, exitPos.y, exitPos.z, Set.<Relative>of(), player.getYRot(), player.getXRot(), true);
        } else {
            entity.teleportTo(exitPos.x, exitPos.y, exitPos.z);
        }

        entity.setDeltaMovement(motion);
        entity.needsSync = true;
        if (entity instanceof LivingEntity living) {
            int invertedDuration = AntarchySettings.dimensionalTearInvertedDurationTicks();
            living.addEffect(new MobEffectInstance(AntarchyObjects.INVERTED_EFFECT.get(), invertedDuration, 0));
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.7F, 0.65F + this.random.nextFloat() * 0.2F);
    }

    private static void cleanupTeleportCooldowns(long gameTime) {
        if (Math.abs(gameTime - lastTeleportCooldownCleanupTick) < TELEPORT_COOLDOWN_TICKS * 4L) {
            return;
        }
        lastTeleportCooldownCleanupTick = gameTime;
        TELEPORT_COOLDOWNS.entrySet().removeIf(entry -> !isCoolingDown(entry.getValue(), gameTime));
    }

    private static boolean isCoolingDown(long cooldownUntil, long gameTime) {
        return cooldownUntil > gameTime && cooldownUntil <= gameTime + TELEPORT_COOLDOWN_TICKS;
    }

    private Vec3 exitPosition() {
        Vec3 facing = this.getViewVector(1.0F);
        if (facing.lengthSqr() < 1.0E-4D) {
            facing = new Vec3(0.0D, 0.0D, 1.0D);
        }
        return this.position().add(facing.normalize().scale(EXIT_OFFSET));
    }

    @Nullable
    private DimensionalTearEntity findLinkedTear() {
        if (this.linkedTear != null && this.linkedTear.isAlive()) {
            return this.linkedTear;
        }
        if (!(this.level() instanceof ServerLevel serverLevel) || this.linkedTearId == null) {
            return null;
        }
        Entity entity = serverLevel.getEntity(this.linkedTearId);
        this.linkedTear = entity instanceof DimensionalTearEntity tear ? tear : null;
        return this.linkedTear;
    }

    private void removeLinkedPair() {
        DimensionalTearEntity linked = this.findLinkedTear();
        if (linked != null && linked.isAlive()) {
            linked.discard();
        }
        this.discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.queenOwnerId != null) {
            Set<UUID> tearIds = QUEEN_TEAR_IDS.get(this.queenOwnerId);
            if (tearIds != null) {
                tearIds.remove(this.getUUID());
                if (tearIds.isEmpty()) {
                    QUEEN_TEAR_IDS.remove(this.queenOwnerId);
                }
            }
        }
        super.remove(reason);
    }

    private int randomEventDelay() {
        int min = Math.max(20, AntarchySettings.dimensionalTearEmergenceMinIntervalTicks());
        int max = Math.max(min, AntarchySettings.dimensionalTearEmergenceMaxIntervalTicks());
        return min + this.random.nextInt(max - min + 1);
    }

    public TearState getTearState() {
        int ordinal = this.entityData.get(STATE);
        TearState[] values = TearState.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : TearState.NORMAL;
    }

    private void setTearState(TearState state) {
        this.entityData.set(STATE, state.ordinal());
    }

    public boolean shouldPlayIdleSound() {
        return this.getTearState() != TearState.OPENING;
    }

    private void tickClientParticles() {
        TearState state = this.getTearState();
        if (this.random.nextInt(state == TearState.NORMAL ? 5 : 2) != 0) {
            return;
        }
        double spread = state == TearState.NORMAL ? 0.65D : 1.15D;
        this.level().addParticle(
                GlimmerEchoes.particle(this, state == TearState.LUCID ? ParticleTypes.END_ROD : ParticleTypes.PORTAL),
                this.getX() + (this.random.nextDouble() - 0.5D) * spread,
                this.getY() + 1.3D + (this.random.nextDouble() - 0.5D) * spread,
                this.getZ() + (this.random.nextDouble() - 0.5D) * spread,
                (this.random.nextDouble() - 0.5D) * 0.05D,
                (this.random.nextDouble() - 0.5D) * 0.05D,
                (this.random.nextDouble() - 0.5D) * 0.05D
        );
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (this.queenOwnerId != null && source.getDirectEntity() instanceof Projectile) {
            this.removeLinkedPair();
            return true;
        }
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public void lavaHurt() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        output.putInt("AgeTicks", this.ageTicks);
        output.putInt("LifetimeTicks", this.lifetimeTicks);
        output.putInt("EventTicks", this.eventTicks);
        output.putInt("NextEventTicks", this.nextEventTicks);
        output.putInt("PendingEvent", this.pendingEvent.ordinal());
        output.putBoolean("GauntletVisualOnly", this.gauntletVisualOnly);
        output.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        output.storeNullable("LinkedTearId", UUIDUtil.CODEC, this.linkedTearId);
        output.putDouble("LinkedX", this.linkedFallbackPos.x);
        output.putDouble("LinkedY", this.linkedFallbackPos.y);
        output.putDouble("LinkedZ", this.linkedFallbackPos.z);
        if (this.queenOwnerId != null) {
            output.store("QueenOwner", UUIDUtil.CODEC, this.queenOwnerId);
            output.putInt("QueenManticoreCount", this.queenManticoreCount);
            output.putBoolean("QueenManticoreSpawned", this.queenManticoreSpawned);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        this.ageTicks = input.getIntOr("AgeTicks", 0);
        this.lifetimeTicks = input.getIntOr("LifetimeTicks", 0);
        this.eventTicks = input.getIntOr("EventTicks", 0);
        this.nextEventTicks = input.getIntOr("NextEventTicks", 0);
        int event = input.getIntOr("PendingEvent", 0);
        TearState[] states = TearState.values();
        this.pendingEvent = event >= 0 && event < states.length ? states[event] : TearState.NORMAL;
        this.gauntletVisualOnly = input.getBooleanOr("GauntletVisualOnly", false);
        this.setGlimmerEcho(input.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        input.read("LinkedTearId", UUIDUtil.CODEC).ifPresent(id -> this.linkedTearId = id);
        this.linkedFallbackPos = new Vec3(input.getDoubleOr("LinkedX", 0.0D), input.getDoubleOr("LinkedY", 0.0D), input.getDoubleOr("LinkedZ", 0.0D));
        input.read("QueenOwner", UUIDUtil.CODEC).ifPresent(id -> {
            this.queenOwnerId = id;
            this.queenManticoreCount = input.getIntOr("QueenManticoreCount", 0);
            this.queenManticoreSpawned = input.getBooleanOr("QueenManticoreSpawned", false);
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<DimensionalTearEntity>("tear_controller", 0, this::tearController));
    }

    private PlayState tearController(AnimationTest<DimensionalTearEntity> state) {
        TearState tearState = this.getTearState();
        double speed = switch (tearState) {
            case UNSTABLE -> 1.8D;
            case LUCID -> 0.65D;
            default -> 1.0D;
        };
        state.controller().setAnimationSpeed(speed);
        return switch (tearState) {
            case OPENING -> state.setAndContinue(OPENING_ANIM);
            case COLLAPSING -> state.setAndContinue(CLOSING_ANIM);
            case LUCID, UNSTABLE -> state.setAndContinue(ACTIVE_IDLE_ANIM);
            default -> state.setAndContinue(CALM_IDLE_ANIM);
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
