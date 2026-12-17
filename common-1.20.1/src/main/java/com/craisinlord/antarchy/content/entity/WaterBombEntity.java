package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class WaterBombEntity extends ThrowableProjectile implements GeoEntity, GlimmerEcho {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    private static final EntityDataAccessor<Boolean> HUGE = SynchedEntityData.defineId(WaterBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(WaterBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<CompoundTag> PATH = SynchedEntityData.defineId(WaterBombEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Float> SCRIPTED_SCALE = SynchedEntityData.defineId(WaterBombEntity.class, EntityDataSerializers.FLOAT);
    private static final float NORMAL_SCALE = 0.5F;
    private static final float HUGE_SCALE = 1.5F;
    private static final float SWELL_FROM_SCALE = 1.0F;
    private static final double SWELL_TICKS = 2.0D;
    private static final double SCRIPTED_RENDER_DISTANCE = 112.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private int lifetimeTicks;
    @Nullable
    private MotionPath path;
    private final Map<UUID, Integer> hitCooldowns = new HashMap<>();

    public WaterBombEntity(EntityType<? extends WaterBombEntity> entityType, Level level) {
        super(entityType, level);
        this.lifetimeTicks = AntarchySettings.waterBombLifetimeTicks();
        this.configureProjectile();
    }

    public WaterBombEntity(Level level, LivingEntity owner) {
        super(AntarchyObjects.WATER_BOMB.get(), owner, level);
        this.lifetimeTicks = AntarchySettings.waterBombLifetimeTicks();
        this.configureProjectile();
    }

    public WaterBombEntity(Level level, LivingEntity owner, boolean huge) {
        this(level, owner);
        this.entityData.set(HUGE, huge);
    }

    public static WaterBombEntity scripted(Level level, LivingEntity owner, MotionPath path, float scale) {
        WaterBombEntity bomb = new WaterBombEntity(level, owner);
        bomb.path = path;
        bomb.entityData.set(PATH, path.save());
        bomb.entityData.set(SCRIPTED_SCALE, scale);
        bomb.followPath();
        bomb.setOldPosAndRot();
        return bomb;
    }

    private void configureProjectile() {
        this.noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HUGE, false);
        this.entityData.define(GLIMMER_ECHO, false);
        this.entityData.define(PATH, new CompoundTag());
        this.entityData.define(SCRIPTED_SCALE, NORMAL_SCALE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PATH.equals(key) && this.level().isClientSide) {
            this.path = MotionPath.load(this.entityData.get(PATH));
        }
    }

    public float renderScale(float partialTick) {
        if (this.path == null) {
            return this.isHuge() ? HUGE_SCALE : NORMAL_SCALE;
        }
        float scale = this.entityData.get(SCRIPTED_SCALE);
        double grown = Mth.clamp((BossClock.renderTime(partialTick) - this.path.startTime()) / SWELL_TICKS, 0.0D, 1.0D);
        return scale <= HUGE_SCALE ? scale : (float) Mth.lerp(grown, SWELL_FROM_SCALE, scale);
    }

    private void followPath() {
        double now = BossClock.now(this.level());
        Vec3 position = this.path.at(now);
        Vec3 motion = position.subtract(this.path.at(now - 1.0D));
        this.setPos(position);
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 heading = motion.lengthSqr() < 1.0E-6D ? this.path.at(now + 1.0D).subtract(position) : motion;
        if (heading.lengthSqr() > 1.0E-6D) {
            this.setYRot((float) (Mth.atan2(heading.z, heading.x) * (180.0D / Math.PI)) - 90.0F);
            this.setXRot((float) (-(Mth.atan2(heading.y, heading.horizontalDistance()) * (180.0D / Math.PI))));
        }
    }

    private void tickPath() {
        this.baseTick();
        this.followPath();
        if (this.tickCount <= 1) {
            this.yRotO = this.getYRot();
            this.xRotO = this.getXRot();
        }
        if (!this.level().isClientSide && BossClock.now(this.level()) >= this.path.endTime()) {
            this.discard();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.path == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
        }
    }

    @Override
    public boolean isInvisible() {
        return this.path != null && this.level().isClientSide && BossClock.now(this.level()) > this.path.endTime() || super.isInvisible();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return this.path != null ? distance < SCRIPTED_RENDER_DISTANCE * SCRIPTED_RENDER_DISTANCE : super.shouldRenderAtSqrDistance(distance);
    }

    @Override
    public boolean shouldBeSaved() {
        return this.path == null && super.shouldBeSaved();
    }

    public boolean isHuge() {
        return this.entityData.get(HUGE);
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
    protected float getGravity() {
        return (float) AntarchySettings.waterBombGravity();
    }

    @Override
    public void tick() {
        if (this.path != null) {
            this.tickPath();
            return;
        }
        super.tick();
        this.realignToMotion();

        this.hitCooldowns.replaceAll((uuid, cd) -> cd - 1);
        this.hitCooldowns.entrySet().removeIf(e -> e.getValue() <= 0);

        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.DRIPPING_WATER), this.getX(), this.getY(), this.getZ(), 3, 0.15D, 0.15D, 0.15D, 0.0D);
            serverLevel.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.SPLASH), this.getX(), this.getY(), this.getZ(), 2, 0.1D, 0.1D, 0.1D, 0.01D);
        }

        this.lifetimeTicks--;
        if (this.lifetimeTicks <= 0) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity entity = result.getEntity();
        if (entity == this.getOwner()) {
            return;
        }
        if (!(entity instanceof LivingEntity living)) {
            return;
        }

        UUID id = entity.getUUID();
        if (this.hitCooldowns.getOrDefault(id, 0) > 0) {
            return;
        }

        float damage = (float) AntarchySettings.waterBombDamage() * (this.isHuge() ? 3.0F : 1.0F)
                * GlimmerEchoes.damageMultiplier(this.getOwner());
        if (living.hurt(AntarchyDamageSources.waterSoaked(this.level(), this, this.getOwner()), damage)) {
            this.hitCooldowns.put(id, 15);
            Vec3 knockDir = living.position().subtract(this.position()).normalize();
            double knockback = AntarchySettings.waterBombKnockback();
            living.push(knockDir.x * knockback, 0.3D, knockDir.z * knockback);
            living.hurtMarked = true;
        }
        living.clearFire();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        if (this.level().isClientSide) {
            return;
        }
        BlockPos blockPos = result.getBlockPos();
        BlockPos hitPos = blockPos.relative(result.getDirection());
        Level level = this.level();
        if (this.getOwner() instanceof Mob && !level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            this.discard();
            return;
        }
        if (level.getBlockState(blockPos).getBlock() instanceof CampfireBlock campfire && level.getBlockState(blockPos).getValue(CampfireBlock.LIT)) {
            level.setBlock(blockPos, level.getBlockState(blockPos).setValue(CampfireBlock.LIT, false), 3);
            this.discard();
            return;
        }
        if (this.isHuge()) {
            for (BlockPos pos : BlockPos.betweenClosed(hitPos.offset(-1, 0, -1), hitPos.offset(1, 0, 1))) {
                if (level.getBlockState(pos).getBlock() instanceof BaseFireBlock) {
                    level.removeBlock(pos, false);
                }
            }
        } else {
            if (level.getBlockState(hitPos).getBlock() instanceof BaseFireBlock) {
                level.removeBlock(hitPos, false);
            } else if (level.isEmptyBlock(hitPos) && level.getBlockState(hitPos.below()).isSolid()) {
                level.setBlock(hitPos, Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1), 3);
                level.scheduleTick(hitPos, Fluids.FLOWING_WATER, 2);
            }
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifetimeTicks", this.lifetimeTicks);
        tag.putBoolean("Huge", this.isHuge());
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lifetimeTicks = tag.contains("LifetimeTicks") ? tag.getInt("LifetimeTicks") : AntarchySettings.waterBombLifetimeTicks();
        if (tag.contains("Huge")) this.entityData.set(HUGE, tag.getBoolean("Huge"));
        this.setGlimmerEcho(tag.getBoolean(GlimmerEchoes.SAVE_KEY));
    }

    private void realignToMotion() {
        Vec3 motion = this.getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6D) {
            return;
        }

        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Mth.atan2(motion.z, motion.x) * (180.0D / Math.PI)) - 90.0F);
        this.setXRot((float) (-(Mth.atan2(motion.y, horizontal) * (180.0D / Math.PI))));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "water_bomb_controller", 0, this::waterBombController));
    }

    private PlayState waterBombController(AnimationState<WaterBombEntity> state) {
        return state.setAndContinue(IDLE_ANIM);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
