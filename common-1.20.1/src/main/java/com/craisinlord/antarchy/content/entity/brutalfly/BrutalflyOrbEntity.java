package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class BrutalflyOrbEntity extends Entity implements GlimmerEcho {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> FIRE = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LAND = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double ARC = 0.18D;
    private static final double LOWEST_ARC = 1.5D;

    public BrutalflyOrbEntity(EntityType<? extends BrutalflyOrbEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static BrutalflyOrbEntity lob(ServerLevel level, BrutalflyEntity boss, Variant variant, Vec3 from, Vec3 to, long fire, long land) {
        BrutalflyOrbEntity orb = new BrutalflyOrbEntity(AntarchyObjects.BRUTALFLY_ORB.get(), level);
        orb.entityData.set(VARIANT, variant.ordinal());
        orb.entityData.set(FROM, from.toVector3f());
        orb.entityData.set(TO, to.toVector3f());
        orb.entityData.set(FIRE, fire);
        orb.entityData.set(LAND, Math.max(fire + 1L, land));
        orb.entityData.set(GLIMMER_ECHO, boss.isGlimmerEcho());
        orb.moveTo(from.x, from.y, from.z, 0.0F, 0.0F);
        return orb;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(VARIANT, Variant.POISON.ordinal());
        this.entityData.define(FROM, new Vector3f());
        this.entityData.define(TO, new Vector3f());
        this.entityData.define(FIRE, 0L);
        this.entityData.define(LAND, 1L);
        this.entityData.define(GLIMMER_ECHO, false);
    }

    public Variant variant() {
        return Variant.byId(this.entityData.get(VARIANT));
    }

    public Vec3 at(double time) {
        long fire = this.entityData.get(FIRE);
        double flight = Math.max(1L, this.entityData.get(LAND) - fire);
        double done = Mth.clamp((time - fire) / flight, 0.0D, 1.0D);
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 to = new Vec3(this.entityData.get(TO));
        double arc = Math.max(LOWEST_ARC, from.distanceTo(to) * ARC);
        return from.lerp(to, done).add(0.0D, arc * 4.0D * done * (1.0D - done), 0.0D);
    }

    @Override
    public void tick() {
        super.tick();
        long now = BossClock.now(this.level());
        this.setPos(this.at(now));
        if (!this.level().isClientSide && now >= this.entityData.get(LAND)) {
            this.discard();
        }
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
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    public enum Variant {
        POISON,
        STICKY;

        private static final Variant[] VALUES = values();

        static Variant byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }
    }
}
