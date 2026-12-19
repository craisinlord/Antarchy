package com.craisinlord.antarchy.content.entity.king;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.anthology.boss.BossClock;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import org.joml.Vector3fc;

public class KingShotEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Vector3fc> FROM = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> TO = SynchedEntityData.defineId(KingShotEntity.class, EntityDataSerializers.VECTOR3);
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
        double fraction = Math.clamp((time - start) / (arrive - start), 0.0D, 1.0D);
        Vec3 from = new Vec3(this.entityData.get(FROM));
        Vec3 to = new Vec3(this.entityData.get(TO));
        return from.lerp(to, fraction);
    }

    @Override
    public void tick() {
        double now = BossClock.now(this.level());
        Vec3 at = this.at(now);
        this.setPos(at.x, at.y, at.z);
        if (!this.level().isClientSide() && now >= this.entityData.get(ARRIVE)) {
            this.discard();
        }
    }

    public AABB getBoundingBoxForCulling() {
        return new AABB(new Vec3(this.entityData.get(FROM)), new Vec3(this.entityData.get(TO))).inflate(2.0D);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return EntityMotionSync.UNPUSHED;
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
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, new Vector3f());
        builder.define(TO, new Vector3f());
        builder.define(START, 0L);
        builder.define(ARRIVE, 1L);
        builder.define(HEAD, 0);
        builder.define(GLIMMER, false);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<KingShotEntity>("spin", 0, state -> state.setAndContinue(this.head() == KingHead.ICE ? ICE_SPIN : FIRE_SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
