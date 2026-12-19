package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class KingShotEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Vector3f> FROM = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TO = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> ARRIVE = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> HEAD = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GLIMMER = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation FIRE_SPIN = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ICE_SPIN = RawAnimation.begin().thenLoop("animation");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public KingShotEntity(EntityType<? extends KingShotEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
        this.setNoGravity(true);
    }

    public static KingShotEntity fire(ServerLevel level, Vec3 from, Vec3 to, long start, long arrive, KingHead head, boolean glimmer) {
        KingShotEntity shot = new KingShotEntity(AntarchyObjects.KING_SHOT.get(), level);
        shot.entityData.set(FROM, from.toVector3f());
        shot.entityData.set(TO, to.toVector3f());
        shot.entityData.set(START, start);
        shot.entityData.set(ARRIVE, Math.max(start + 1L, arrive));
        shot.entityData.set(HEAD, head.ordinal());
        shot.entityData.set(GLIMMER, glimmer);
        shot.setPos(from.x, from.y, from.z);
        level.addFreshEntity(shot);
        return shot;
    }

    public KingHead head() {
        return KingHead.byId(this.entityData.get(HEAD));
    }

    public boolean glimmer() {
        return this.entityData.get(GLIMMER);
    }

    public Vec3 way() {
        return new Vec3(this.entityData.get(TO)).subtract(new Vec3(this.entityData.get(FROM))).normalize();
    }

    public Vec3 at(double time) {
        double start = this.entityData.get(START);
        double arrive = this.entityData.get(ARRIVE);
        double fraction = Mth.clamp((time - start) / (arrive - start), 0.0D, 1.0D);
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 to = new Vec3(this.entityData.get(TO));
        return from.lerp(to, fraction);
    }

    @Override
    public void tick() {
        double now = BossClock.now(this.level());
        Vec3 at = this.at(now);
        this.setPos(at.x, at.y, at.z);
        if (!this.level().isClientSide && now >= this.entityData.get(ARRIVE)) {
            this.discard();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(new Vec3(this.entityData.get(FROM)), new Vec3(this.entityData.get(TO))).inflate(2.0D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(FROM, new Vector3f());
        this.entityData.define(TO, new Vector3f());
        this.entityData.define(START, 0L);
        this.entityData.define(ARRIVE, 1L);
        this.entityData.define(HEAD, 0);
        this.entityData.define(GLIMMER, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(this.head() == KingHead.ICE ? ICE_SPIN : FIRE_SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
