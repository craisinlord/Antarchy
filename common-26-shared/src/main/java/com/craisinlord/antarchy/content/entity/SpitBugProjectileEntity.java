package com.craisinlord.antarchy.content.entity;

import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import com.craisinlord.antarchy.content.effect.GoopedEffectHooks;
import com.craisinlord.antarchy.content.entity.bug.Goo;
import com.craisinlord.antarchy.content.util.BlockSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class SpitBugProjectileEntity extends ThrowableItemProjectile {
    public static final float DEFAULT_DIRECT_HIT_DAMAGE = 8.0F;
    private static final EntityDataAccessor<Boolean> LINGERING =
            SynchedEntityData.defineId(SpitBugProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DRYING =
            SynchedEntityData.defineId(SpitBugProjectileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final String PUDDLE_KEY = "Puddle";
    private static final float GRAVITY = 0.03F;
    private static final int MAX_FLIGHT_TICKS = 160;
    private static final double SPLASH = 1.4D;
    private static final int GOOPED_TICKS = 30;

    private int lingeringTicks;
    private int dryingTicks;
    @Nullable
    private float[] lie;

    public SpitBugProjectileEntity(EntityType<? extends SpitBugProjectileEntity> entityType, Level level) {
        super(entityType, level);
    }

    public SpitBugProjectileEntity(EntityType<? extends SpitBugProjectileEntity> entityType, LivingEntity owner, Level level) {
        super(entityType, owner, level, new ItemStack(Items.SLIME_BALL));
    }

    public static Vec3 throwTo(Vec3 from, Vec3 to, int ticks) {
        return Goo.throwTo(from, to, ticks, GRAVITY, true);
    }

    public static boolean isGooped(LivingEntity entity) {
        Holder<MobEffect> gooped = GoopedEffectHooks.holder();
        return gooped != null && entity.hasEffect(gooped);
    }

    public static void applyGooped(LivingEntity target, int durationTicks) {
        Holder<MobEffect> gooped = GoopedEffectHooks.holder();
        if (gooped != null) {
            target.addEffect(new MobEffectInstance(gooped, durationTicks, 0, false, true, true));
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LINGERING, false);
        builder.define(DRYING, false);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        if (this.isLingering()) {
            tag.putInt(PUDDLE_KEY, this.lingeringTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        int puddle = tag.getIntOr(PUDDLE_KEY, -1);
        if (puddle >= 0) {
            this.entityData.set(LINGERING, true);
            this.lingeringTicks = puddle;
        }
    }

    @Override
    protected Item getDefaultItem() {
        return Items.SLIME_BALL;
    }

    @Override
    protected double getDefaultGravity() {
        return GRAVITY;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return !(target instanceof SpitBugEntity) && !(target instanceof SpringbugEntity) && super.canHitEntity(target);
    }

    public boolean isLingering() {
        return this.entityData.get(LINGERING);
    }

    public boolean isDrying() {
        return this.entityData.get(DRYING);
    }

    public float spread(float partialTick) {
        float grown = Math.min(1.0F, (this.lingeringTicks + partialTick) / 5.0F);
        return this.isDrying() ? grown * Math.max(0.0F, 1.0F - (this.dryingTicks + partialTick) / Goo.DRIES) : grown;
    }

    @Nullable
    public float[] lie() {
        return this.lie;
    }

    public void launch(Vec3 from, Vec3 velocity) {
        this.setPos(from.x, from.y, from.z);
        this.setDeltaMovement(velocity);
        this.needsSync = true;
    }

    public void splat(Vec3 floor) {
        this.entityData.set(LINGERING, true);
        this.lingeringTicks = 0;
        this.noPhysics = true;
        this.setPos(Math.round(floor.x), floor.y, Math.round(floor.z));
        this.setDeltaMovement(Vec3.ZERO);
        this.needsSync = true;
        this.playSound(BlockSounds.vanilla("block.slime_block.place"), 1.0F, 0.7F);
    }

    public void dryUp() {
        this.lingeringTicks = Math.max(this.lingeringTicks, Goo.LASTS - Goo.DRIES);
    }

    @Override
    public void tick() {
        if (this.isLingering()) {
            this.tickPuddle();
            return;
        }
        super.tick();
        if (this.level().isClientSide()) {
            this.level().addParticle(ParticleTypes.ITEM_SLIME, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        } else if (this.tickCount > MAX_FLIGHT_TICKS) {
            this.discard();
        }
    }

    private void tickPuddle() {
        this.lingeringTicks++;
        this.setDeltaMovement(Vec3.ZERO);
        if (this.level().isClientSide()) {
            this.dryingTicks = this.isDrying() ? this.dryingTicks + 1 : 0;
            if (this.lie == null || this.lingeringTicks % 10 == 2) {
                this.lie = Goo.lie(this.level(), this.position());
            }
            return;
        }
        if (this.lingeringTicks >= Goo.LASTS - Goo.DRIES) {
            this.entityData.set(DRYING, true);
        }
        if (this.lingeringTicks % 4 == 0) {
            BlockPos here = BlockPos.containing(this.getX(), this.getY() + 0.1D, this.getZ());
            if (this.washedAway(here)) {
                this.playSound(BlockSounds.vanilla("block.slime_block.break"), 0.8F, 1.3F);
                this.discard();
                return;
            }
            for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(Goo.RADIUS + 1.0D, 0.6D, Goo.RADIUS + 1.0D),
                    entity -> entity.isAlive() && !entity.isSpectator() && !(entity instanceof SpitBugEntity) && Goo.covers(this, entity))) {
                applyGooped(target, GOOPED_TICKS);
            }
        }
        if (this.lingeringTicks >= Goo.LASTS) {
            this.discard();
        }
    }

    private boolean washedAway(BlockPos here) {
        for (BlockPos near : BlockPos.betweenClosed(here.offset(-1, 0, -1), here)) {
            if (this.level().getFluidState(near).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        if (this.level().isClientSide()) {
            return;
        }
        Vec3 at = this.position();
        this.splash(result.getEntity(), at);
        BlockHitResult floor = this.level().clip(new ClipContext(at, at.add(0.0D, -5.0D, 0.0D),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (floor.getType() == HitResult.Type.MISS) {
            this.discard();
        } else {
            this.splat(floor.getLocation());
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        Vec3 at = result.getLocation();
        if (result.getDirection() == Direction.UP) {
            if (!this.level().isClientSide()) {
                this.splash(null, at);
                this.splat(at);
            }
            return;
        }
        Vec3 off = new Vec3(result.getDirection().getStepX(), result.getDirection().getStepY(), result.getDirection().getStepZ()).scale(0.35D);
        this.setPos(at.x + off.x, at.y + off.y, at.z + off.z);
        this.setDeltaMovement(0.0D, Math.min(0.0D, this.getDeltaMovement().y) * 0.3D, 0.0D);
    }

    private void splash(@Nullable Entity direct, Vec3 at) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y + 0.2D, at.z, 30, 0.8D, 0.2D, 0.8D, 0.1D);
        Entity owner = this.getOwner();
        for (LivingEntity target : this.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(SPLASH + 1.0D, 1.5D, SPLASH + 1.0D), Entity::isAlive)) {
            double x = target.getX() - at.x;
            double z = target.getZ() - at.z;
            double reach = SPLASH + target.getBbWidth() * 0.5D;
            if (target != direct && (x * x + z * z > reach * reach || !this.canHitEntity(target))) {
                continue;
            }
            target.hurtServer(serverLevel, owner instanceof SpitBugEntity
                    ? AntarchyDamageSources.spitBugDisrespect(serverLevel, this, owner)
                    : this.damageSources().magic(), DEFAULT_DIRECT_HIT_DAMAGE);
            applyGooped(target, target == direct ? GoopedEffectHooks.PROJECTILE_DURATION_TICKS : GOOPED_TICKS * 2);
        }
    }
}
