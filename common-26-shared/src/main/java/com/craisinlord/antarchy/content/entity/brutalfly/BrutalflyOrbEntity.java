package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class BrutalflyOrbEntity extends Entity implements GlimmerEcho {
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> FROM = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> TO = SynchedEntityData.defineId(BrutalflyOrbEntity.class, EntityDataSerializers.VECTOR3);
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
        orb.setPos(from);
        return orb;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VARIANT, Variant.POISON.ordinal());
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(FIRE, 0L);
        builder.define(LAND, 1L);
        builder.define(GLIMMER_ECHO, false);
    }

    public Variant variant() {
        return Variant.byId(this.entityData.get(VARIANT));
    }

    public Vec3 at(double time) {
        long fire = this.entityData.get(FIRE);
        double flight = Math.max(1L, this.entityData.get(LAND) - fire);
        double done = Math.clamp((time - fire) / flight, 0.0D, 1.0D);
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
        if (!this.level().isClientSide() && now >= this.entityData.get(LAND)) {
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
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    public enum Variant {
        POISON,
        STICKY;

        private static final Variant[] VALUES = values();

        static Variant byId(int id) {
            return VALUES[Math.clamp(id, 0, VALUES.length - 1)];
        }
    }
}
