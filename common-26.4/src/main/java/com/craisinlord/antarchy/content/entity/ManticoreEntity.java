package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.entity.AntarchyEffectGuard;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.worldgen.thoraxis.ThoraxisUndersideManager;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.gravity.GravityDirection;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.util.GeckoLibUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class ManticoreEntity extends Monster implements GeoEntity, GlimmerEcho, AntarchyEffectGuard {
    private static final String SUMMONER_KEY = "QueenSummoner";
    private static final String PLAYER_SUMMONER_KEY = "PlayerSummoner";
    private static final int LOST_SUMMONER_GRACE_TICKS = 200;
    private static final int TAKEOFF_COOLDOWN_TICKS = 40;
    private static final int STING_COOLDOWN_TICKS = 60;
    private static final int GLIMMER_MIN_STING_COOLDOWN_TICKS = 10;
    private static final Identifier GLIMMER_DAMAGE_ID =
            Antarchy.id("manticore_glimmer_damage");
    private static final float STING_CHANCE = 0.35F;
    private static final int SWARM_RETARGET_INTERVAL = 40;
    private static final int BASE_XP_REWARD = 12;
    private static final String GLIMMER_ECHO_OWNER_KEY = "GlimmerEchoOwner";
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(ManticoreEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation FLY_ANIM = RawAnimation.begin().thenLoop("fly");
    private static final RawAnimation BITE_ANIM = RawAnimation.begin().thenPlay("bite");
    private static final RawAnimation FLY_BITE_ANIM = RawAnimation.begin().thenPlay("fly_bite");
    private static final RawAnimation STING_ANIM = RawAnimation.begin().thenPlay("sting");
    private static final RawAnimation FLY_START_ANIM = RawAnimation.begin().thenPlay("fly_start");
    private static final RawAnimation FLY_LAND_ANIM = RawAnimation.begin().thenPlay("fly_land");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private UUID summonerId;
    @Nullable
    private UUID playerSummonerId;
    private int lostSummonerTicks;
    private int takeoffCooldown;
    private int stingCooldown;
    private boolean wasFlyingLastTick;
    @Nullable
    private UUID glimmerEchoOwner;

    public ManticoreEntity(EntityType<? extends ManticoreEntity> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 10, true);
        this.xpReward = BASE_XP_REWARD;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(GLIMMER_ECHO, false);
    }

    @Override
    public boolean isGlimmerEcho() {
        return this.entityData.get(GLIMMER_ECHO);
    }

    @Override
    public void setGlimmerEcho(boolean glimmerEcho) {
        this.entityData.set(GLIMMER_ECHO, glimmerEcho);
        this.xpReward = glimmerEcho ? 0 : BASE_XP_REWARD;
    }

    @Override
    public void setGlimmerEchoOwner(@Nullable UUID owner) {
        this.glimmerEchoOwner = owner;
    }

    @Override
    protected Component getTypeName() {
        return this.isGlimmerEcho() ? Component.translatable("entity.antarchy.manticore.glimmer") : super.getTypeName();
    }

    @Override
    protected void dropFromLootTable(ServerLevel level, DamageSource damageSource, boolean causedByPlayer) {
        if (!this.isGlimmerEcho()) {
            super.dropFromLootTable(level, damageSource, causedByPlayer);
        }
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, AntarchySettings.manticoreHealth())
                .add(Attributes.MOVEMENT_SPEED, 0.55D)
                .add(Attributes.FLYING_SPEED, 2.6D)
                .add(Attributes.ATTACK_DAMAGE, AntarchySettings.manticoreAttackDamage())
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D);
    }

    public static boolean canSpawn(EntityType<ManticoreEntity> type, ServerLevelAccessor level, EntitySpawnReason spawnReason, BlockPos pos, RandomSource random) {
        if (spawnReason == EntitySpawnReason.SPAWN_ITEM_USE || spawnReason == EntitySpawnReason.SPAWNER
                || spawnReason == EntitySpawnReason.TRIAL_SPAWNER || spawnReason == EntitySpawnReason.COMMAND
                || spawnReason == EntitySpawnReason.MOB_SUMMONED) {
            return true;
        }
        if (pos.getY() >= 0 || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (ThoraxisUndersideManager.isUndersideCeilingSpawn(type, level, pos)) {
            return true;
        }
        BlockState below = level.getBlockState(pos.below());
        boolean floorSupport = !below.is(Blocks.BEDROCK) && below.isFaceSturdy(level, pos.below(), Direction.UP);
        return floorSupport
                && level.isEmptyBlock(pos)
                && Monster.checkMonsterSpawnRules(type, level, spawnReason, pos, random);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.getNodeEvaluator().setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new ManticoreAttackGoal(this));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, (entity, serverLevel) -> this.canTargetEntity(entity)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason, @Nullable SpawnGroupData spawnData) {
        ConfiguredMobSpawnUtil.applyConfiguredHealth(this, AntarchySettings.manticoreHealth());
        return super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
    }

    public void markQueenSummoned(UUID queenId) {
        this.summonerId = queenId;
        this.playerSummonerId = null;
        this.lostSummonerTicks = 0;
        this.setPersistenceRequired();
    }

    public void markPlayerSummoned(UUID playerId) {
        this.playerSummonerId = playerId;
        this.summonerId = null;
        this.lostSummonerTicks = 0;
        this.setPersistenceRequired();
    }

    public boolean isSummonedBy(UUID queenId) {
        return queenId.equals(this.summonerId);
    }

    public boolean isQueenSummoned() {
        return this.summonerId != null;
    }

    public boolean isPlayerSummoned() {
        return this.playerSummonerId != null;
    }

    @Override
    protected boolean considersEntityAsAlly(Entity entity) {
        if (entity != null && this.playerSummonerId != null && entity.getUUID().equals(this.playerSummonerId)) {
            return true;
        }
        return super.considersEntityAsAlly(entity);
    }

    public static int countSummonedBy(ServerLevel level, UUID queenId) {
        int count = 0;
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ManticoreEntity manticore && manticore.isAlive() && manticore.isSummonedBy(queenId)) {
                count++;
            }
        }
        return count;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return this.summonerId == null && this.playerSummonerId == null && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return this.summonerId != null || this.playerSummonerId != null || super.requiresCustomPersistence();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }
        if (this.isGlimmerEcho()) {
            GlimmerEchoes.tickAmbient(this, 8, 3);
            if (GlimmerEchoes.tickOwnedSummon(this, this.glimmerEchoOwner)) {
                return;
            }
        }

        this.tickQueenSummonInversionRule();

        boolean flying = !this.onGround();
        if (flying != this.wasFlyingLastTick) {
            this.triggerAnim("controller", flying ? "fly_start" : "fly_land");
            this.wasFlyingLastTick = flying;
        }
        if (flying && this.tickCount % 16 == 0) {
            this.playSound(AntarchySoundEvents.MANTICORE_FLY.get(), 0.65F, 0.9F + this.random.nextFloat() * 0.2F);
        }

        if (this.takeoffCooldown > 0) {
            this.takeoffCooldown--;
        }
        if (this.stingCooldown > 0) {
            this.stingCooldown--;
        }

        this.tickQueenSummonCleanup();
        this.tickPlayerSummonCleanup();

        this.tickPlayerSummonTarget();
        this.tickQueenSummonTarget();

        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive()) {
            if (this.onGround() && this.takeoffCooldown <= 0 && this.distanceToSqr(target) > 6.0D) {
                this.takeoff();
            }
            if (!this.isPlayerSummoned() && !this.isQueenSummoned()
                    && this.tickCount % SWARM_RETARGET_INTERVAL == 0) {
                this.spreadSwarmTarget(target);
            }
        }
    }

    private void tickPlayerSummonTarget() {
        if (this.playerSummonerId == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity entity = serverLevel.getEntity(this.playerSummonerId);
        if (!(entity instanceof Player player) || !player.isAlive()) {
            return;
        }
        LivingEntity target = player.getLastHurtMob();
        if (target == null || !target.isAlive() || !this.canTargetEntity(target)) {
            target = player.getLastHurtByMob();
        }
        if (target != null && target.isAlive() && this.canTargetEntity(target)) {
            if (this.getTarget() != target) {
                this.setTarget(target);
            }
        } else if (this.getTarget() != null && !this.canTargetEntity(this.getTarget())) {
            this.setTarget(null);
        }
    }

    private void tickQueenSummonTarget() {
        if (this.summonerId == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity entity = serverLevel.getEntity(this.summonerId);
        if (!(entity instanceof QueenEntity queen) || !queen.isAlive()) {
            return;
        }
        LivingEntity attacker = this.getLastHurtByMob();
        if (attacker instanceof Player && attacker.isAlive() && this.canTargetEntity(attacker)
                && this.tickCount - this.getLastHurtByMobTimestamp() <= QUEEN_SUMMON_PEEL_TICKS) {
            if (this.getTarget() != attacker) {
                this.setTarget(attacker);
            }
            return;
        }
        LivingEntity target = queen.getTarget();
        if (target != null && target.isAlive() && this.canTargetEntity(target)) {
            if (this.getTarget() != target) {
                this.setTarget(target);
            }
        } else if (this.getTarget() != null) {
            this.setTarget(null);
        }
    }

    private boolean canTargetEntity(LivingEntity target) {
        if (target == null || target == this || this.isAlliedTo(target) || target.isAlliedTo(this)) {
            return false;
        }
        if (this.playerSummonerId != null) {
            if (!(this.level() instanceof ServerLevel serverLevel)) {
                return false;
            }
            Entity entity = serverLevel.getEntity(this.playerSummonerId);
            if (!(entity instanceof Player player)) {
                return false;
            }
            return target == player.getLastHurtMob() || target == player.getLastHurtByMob();
        }
        return true;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target != null && !this.canTargetEntity(target) ? null : target);
    }

    private void tickQueenSummonCleanup() {
        if (this.summonerId == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity summoner = serverLevel.getEntity(this.summonerId);
        if (summoner instanceof QueenEntity queen && queen.isAlive()) {
            this.lostSummonerTicks = 0;
            this.lastSummonerPos = queen.blockPosition();
            return;
        }
        if (this.lastSummonerPos != null && !serverLevel.hasChunkAt(this.lastSummonerPos)) {
            return;
        }
        if (++this.lostSummonerTicks > LOST_SUMMONER_GRACE_TICKS) {
            this.discard();
        }
    }

    private void tickPlayerSummonCleanup() {
        if (this.playerSummonerId == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Entity summoner = serverLevel.getEntity(this.playerSummonerId);
        if (summoner instanceof Player player && player.isAlive()) {
            this.lostSummonerTicks = 0;
            return;
        }
        if (++this.lostSummonerTicks > LOST_SUMMONER_GRACE_TICKS) {
            this.discard();
        }
    }

    public static void discardSummonedBy(ServerLevel level, UUID queenId) {
        List<ManticoreEntity> summoned = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof ManticoreEntity manticore && manticore.isAlive() && manticore.isSummonedBy(queenId)) {
                summoned.add(manticore);
            }
        }
        for (ManticoreEntity manticore : summoned) {
            level.sendParticles(ParticleTypes.REVERSE_PORTAL,
                    manticore.getX(), manticore.getY() + manticore.getBbHeight() * 0.5D, manticore.getZ(),
                    24, 0.5D, 0.5D, 0.5D, 0.1D);
            manticore.discard();
        }
    }

    private static final int QUEEN_SUMMON_PEEL_TICKS = 100;
    private static final String SUMMONER_POS_KEY = "QueenSummonerPos";
    @Nullable
    private BlockPos lastSummonerPos;

    private void takeoff() {
        this.takeoffCooldown = TAKEOFF_COOLDOWN_TICKS;
        this.setDeltaMovement(this.getDeltaMovement().add(oppositeGravity(this).scale(0.55D)));
        this.needsSync = true;
        LivingEntity target = this.getTarget();
        if (target != null) {
            Vec3 above = target.position().add(oppositeGravity(this).scale(3.0D));
            this.getMoveControl().setWantedPosition(above.x, above.y, above.z, 1.2D);
        }
    }

    private void spreadSwarmTarget(LivingEntity currentTarget) {
        List<Player> nearbyPlayers = this.level().getEntitiesOfClass(
                Player.class,
                this.getBoundingBox().inflate(this.getAttributeValue(Attributes.FOLLOW_RANGE)),
                player -> player.isAlive() && this.canAttack(player));
        if (nearbyPlayers.size() < 2) {
            return;
        }

        List<ManticoreEntity> swarm = this.level().getEntitiesOfClass(
                ManticoreEntity.class,
                this.getBoundingBox().inflate(32.0D),
                manticore -> manticore != this && manticore.isAlive());

        Player bestPlayer = null;
        int bestLoad = Integer.MAX_VALUE;
        for (Player player : nearbyPlayers) {
            int load = 0;
            for (ManticoreEntity manticore : swarm) {
                if (manticore.getTarget() == player) {
                    load++;
                }
            }
            if (load < bestLoad) {
                bestLoad = load;
                bestPlayer = player;
            }
        }

        int currentLoad = 0;
        for (ManticoreEntity manticore : swarm) {
            if (manticore.getTarget() == currentTarget) {
                currentLoad++;
            }
        }
        if (bestPlayer != null && bestPlayer != currentTarget && currentLoad - bestLoad >= 2) {
            this.setTarget(bestPlayer);
        }
    }

    private static Vec3 oppositeGravity(Entity entity) {
        return GravityApi.isGravityInverted(entity) ? new Vec3(0.0D, -1.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
    }

    private void tickQueenSummonInversionRule() {
        if (!this.isQueenSummoned() || this.canUseQueenSummonInversion()) {
            return;
        }
        if (this.hasEffect(AntarchyObjects.INVERTED_EFFECT.get())) {
            this.removeEffect(AntarchyObjects.INVERTED_EFFECT.get());
        }
        if (GravityApi.isGravityInverted(this) && GravityApi.isGravityForced(this)) {
            GravityApi.setGravityDirection(this, GravityDirection.DOWN, false);
        }
        this.setNoGravity(false);
    }

    private boolean canUseQueenSummonInversion() {
        return ThoraxisUndersideManager.isThoraxis(this.level())
                && this.getY() < ThoraxisUndersideManager.GRAVITY_FLIP_Y + 4;
    }

    void performSting(LivingEntity enemy) {
        this.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
        this.playSound(AntarchySoundEvents.MANTICORE_BITE.get(), 0.9F, 0.95F + this.random.nextFloat() * 0.1F);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE)
                * GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner);
        if (this.level() instanceof ServerLevel serverLevel && enemy.hurtServer(serverLevel, this.damageSources().mobAttack(this), damage)) {
            enemy.addEffect(new MobEffectInstance(MobEffects.POISON, AntarchySettings.manticoreStingPoisonTicks(), 0), this);
        }
        this.stingCooldown = this.isGlimmerEcho()
                ? Math.max(GLIMMER_MIN_STING_COOLDOWN_TICKS, (int) Math.round(STING_COOLDOWN_TICKS
                        * Math.max(0.0D, AntarchySettings.glimmerQueenCooldownMultiplier())))
                : STING_COOLDOWN_TICKS;
        this.triggerAnim("controller", "sting");
    }

    boolean stingReady() {
        return this.stingCooldown <= 0;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        float multiplier = GlimmerEchoes.ownerDamageMultiplier(this, this.glimmerEchoOwner);
        AttributeInstance attackDamage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        boolean scaled = multiplier != 1.0F && attackDamage != null;
        if (scaled) {
            attackDamage.addOrUpdateTransientModifier(new AttributeModifier(GLIMMER_DAMAGE_ID,
                    multiplier - 1.0D, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        boolean hurt;
        try {
            hurt = super.doHurtTarget(level, target);
        } finally {
            if (scaled) {
                attackDamage.removeModifier(GLIMMER_DAMAGE_ID);
            }
        }
        if (hurt) {
            this.playSound(AntarchySoundEvents.MANTICORE_BITE.get(), 0.9F, 0.95F + this.random.nextFloat() * 0.1F);
            this.triggerAnim("controller", this.onGround() ? "bite" : "fly_bite");
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return AntarchySoundEvents.MANTICORE_IDLE.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(AntarchySoundEvents.MANTICORE_WALK.get(), 0.55F, 0.9F + this.random.nextFloat() * 0.2F);
    }

    @Override
    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public Boolean antarchy$effectDecision(MobEffectInstance effectInstance) {
        if (this.isQueenSummoned() && effectInstance.is(AntarchyObjects.INVERTED_EFFECT.get())) {
            return this.canUseQueenSummonInversion();
        }
        return null;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.storeNullable(SUMMONER_KEY, UUIDUtil.CODEC, this.summonerId);
        if (this.lastSummonerPos != null) {
            tag.putLong(SUMMONER_POS_KEY, this.lastSummonerPos.asLong());
        }
        tag.storeNullable(PLAYER_SUMMONER_KEY, UUIDUtil.CODEC, this.playerSummonerId);
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        tag.storeNullable(GLIMMER_ECHO_OWNER_KEY, UUIDUtil.CODEC, this.glimmerEchoOwner);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        this.summonerId = tag.read(SUMMONER_KEY, UUIDUtil.CODEC).orElse(null);
        this.playerSummonerId = tag.read(PLAYER_SUMMONER_KEY, UUIDUtil.CODEC).orElse(null);
        this.lastSummonerPos = tag.getLong(SUMMONER_POS_KEY).map(BlockPos::of).orElse(null);
        this.lostSummonerTicks = 0;
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        this.glimmerEchoOwner = tag.read(GLIMMER_ECHO_OWNER_KEY, UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<ManticoreEntity>("controller", 3, this::locomotionPredicate)
                .receiveTriggeredAnimations()
                .triggerableAnim("bite", BITE_ANIM)
                .triggerableAnim("fly_bite", FLY_BITE_ANIM)
                .triggerableAnim("sting", STING_ANIM)
                .triggerableAnim("fly_start", FLY_START_ANIM)
                .triggerableAnim("fly_land", FLY_LAND_ANIM));
    }

    private PlayState locomotionPredicate(AnimationTest<ManticoreEntity> state) {
        if (state.controller().isPlayingTriggeredAnimation()) {
            return PlayState.CONTINUE;
        }
        if (!this.onGround()) {
            return state.setAndContinue(FLY_ANIM);
        }
        if (state.isMoving()) {
            return state.setAndContinue(WALK_ANIM);
        }
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    private static class ManticoreAttackGoal extends MeleeAttackGoal {
        private final ManticoreEntity manticore;

        ManticoreAttackGoal(ManticoreEntity manticore) {
            super(manticore, 1.6D, true);
            this.manticore = manticore;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity enemy) {
            if (this.canPerformAttack(enemy) && this.isTimeToAttack()) {
                this.resetAttackCooldown();
                if (this.manticore.onGround() && this.manticore.stingReady() && this.manticore.getRandom().nextFloat() < STING_CHANCE) {
                    this.manticore.performSting(enemy);
                    return;
                }
                this.manticore.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
                if (this.manticore.level() instanceof ServerLevel serverLevel) {
                    this.manticore.doHurtTarget(serverLevel, enemy);
                }
                return;
            }
            super.checkAndPerformAttack(enemy);
        }
    }
}
