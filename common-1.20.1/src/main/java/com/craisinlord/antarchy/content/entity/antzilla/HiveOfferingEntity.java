package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class HiveOfferingEntity extends Entity {
    private static final EntityDataAccessor<Long> HIT_AT = SynchedEntityData.defineId(HiveOfferingEntity.class, EntityDataSerializers.LONG);
    private static final double FROM = 47.0D;
    private static final double REACHES = 10.0D;
    private static final double PACE = 0.24D;
    private static final double FLEES = 0.42D;
    public static final int FLEE_TICKS = 30;

    @Nullable
    private AntzillaHiveEntity hive;
    private int glides;
    private Vec3 glidesTo = Vec3.ZERO;
    private float turnsTo;

    public HiveOfferingEntity(EntityType<? extends HiveOfferingEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static HiveOfferingEntity carry(ServerLevel level, AntzillaHiveEntity hive, double angle) {
        HiveOfferingEntity offering = new HiveOfferingEntity(AntarchyObjects.HIVE_OFFERING.get(), level);
        offering.hive = hive;
        double x = hive.getX() + Math.sin(angle) * FROM;
        double z = hive.getZ() + Math.cos(angle) * FROM;
        offering.moveTo(x, hive.getY() + HiveShape.SHELF_HEIGHT, z, (float) -Math.toDegrees(angle + Math.PI), 0.0F);
        return offering;
    }

    public static BlockState uranium() {
        return BuiltInRegistries.BLOCK.get(Antarchy.id("uranium_block")).defaultBlockState();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(HIT_AT, -1L);
    }

    public boolean carrying() {
        return this.entityData.get(HIT_AT) < 0L;
    }

    public float sinceHit(float partialTick) {
        return this.carrying() ? 0.0F : this.level().getGameTime() - this.entityData.get(HIT_AT) + partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level)) {
            if (this.glides > 0) {
                double share = 1.0D / this.glides--;
                this.setPos(this.position().lerp(this.glidesTo, share));
                this.setYRot(Mth.rotLerp((float) share, this.getYRot(), this.turnsTo));
            }
            return;
        }
        AntzillaHiveEntity hive = this.hive;
        if (hive == null || hive.isRemoved()) {
            this.discard();
            return;
        }
        if (this.carrying() && !hive.hungry()) {
            this.spill(level);
        }
        Vec3 goal = hive.mealFor(this.position());
        double angle = Math.atan2(this.getX() - goal.x, this.getZ() - goal.z);
        double r = Math.hypot(this.getX() - goal.x, this.getZ() - goal.z) + (this.carrying() ? -PACE : FLEES);
        double x = goal.x + Math.sin(angle) * r;
        double z = goal.z + Math.cos(angle) * r;
        double ground = GroundSurface.height(level, Mth.floor(x), Mth.floor(z), this.getY());
        this.setPos(x, Double.isNaN(ground) ? this.getY() : ground, z);
        this.setYRot((float) -Math.toDegrees(this.carrying() ? angle + Math.PI : angle));
        if (this.tickCount % 6 == 0) {
            this.playSound(SoundEvents.SPIDER_STEP, 0.8F, 0.8F + this.random.nextFloat() * 0.3F);
        }
        if (this.carrying() && r <= REACHES) {
            hive.delivered(level);
            this.discard();
        } else if (!this.carrying() && this.sinceHit(0.0F) >= FLEE_TICKS) {
            this.discard();
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        this.glidesTo = new Vec3(x, y, z);
        this.turnsTo = yRot;
        this.glides = steps;
    }

    private void spill(ServerLevel level) {
        this.entityData.set(HIT_AT, level.getGameTime());
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, uranium()), this.getX(), this.getY() + 1.8D, this.getZ(), 30, 0.4D, 0.4D, 0.4D, 0.15D);
        this.playSound(uranium().getSoundType().getBreakSound(), 2.0F, 0.8F);
        this.playSound(SoundEvents.SILVERFISH_HURT, 1.5F, 0.6F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getEntity() instanceof Player) || !this.carrying()) {
            return false;
        }
        if (this.level() instanceof ServerLevel level) {
            this.spill(level);
            if (this.hive != null) {
                this.hive.spilled();
            }
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return this.carrying();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(7.0D);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
