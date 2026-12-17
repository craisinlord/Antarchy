package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.boss.BossSyncTags;
import com.craisinlord.anthology.boss.MotionPath;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;

public class AntzillaMissileEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(AntzillaMissileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> MOTION = SynchedEntityData.defineId(AntzillaMissileEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> HANG = SynchedEntityData.defineId(AntzillaMissileEntity.class, EntityDataSerializers.INT);
    public static final double ROCK_UP = 1.2D;
    private static final double SHOT_ARC = 3.0D;
    private static final double METEOR_ARC = 0.0D;
    private static final int RETURN_TICKS = 14;
    private static final double HEAD_UP = 10.0D;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private MotionPath path;
    @Nullable
    private AntzillaEntity returnsTo;
    private boolean returning;

    public AntzillaMissileEntity(EntityType<? extends AntzillaMissileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    static AntzillaMissileEntity shot(Level level, Kind kind, Vec3 from, Vec3 to, int ticks) {
        AntzillaMissileEntity missile = new AntzillaMissileEntity(AntarchyObjects.ANTZILLA_MISSILE.get(), level);
        missile.entityData.set(KIND, kind.ordinal());
        missile.setPos(from);
        double arc = kind == Kind.SHOT || kind == Kind.BIG_SHOT ? SHOT_ARC + from.distanceTo(to) * 0.1D : METEOR_ARC;
        missile.fly(MotionPath.from(BossClock.now(level), from).arc(ticks, to, MotionPath.Ease.LINEAR, arc).build());
        return missile;
    }

    static AntzillaMissileEntity dropped(Level level, Kind kind, Vec3 from, Vec3 to, int hang, int ticks) {
        AntzillaMissileEntity missile = new AntzillaMissileEntity(AntarchyObjects.ANTZILLA_MISSILE.get(), level);
        missile.entityData.set(KIND, kind.ordinal());
        missile.entityData.set(HANG, hang);
        missile.setPos(from);
        missile.fly(MotionPath.from(BossClock.now(level), from).to(hang, from, MotionPath.Ease.LINEAR)
                .to(ticks, to, MotionPath.Ease.IN).build());
        return missile;
    }

    public float hanging(float partialTick) {
        int hang = this.entityData.get(HANG);
        if (hang <= 0 || this.path == null) {
            return -1.0F;
        }
        double held = (BossClock.renderTime(partialTick) - this.path.startTime()) / hang;
        return held < 1.0D ? (float) Math.max(held, 0.0D) : -1.0F;
    }

    void returnsTo(AntzillaEntity boss) {
        this.returnsTo = boss;
    }

    private void fly(MotionPath path) {
        this.path = path;
        this.entityData.set(MOTION, BossSyncTags.encode(path.save()));
    }

    public Kind kind() {
        return Kind.values()[Math.clamp(this.entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public boolean waiting() {
        return this.kind() == Kind.DUD && this.path == null && !this.returning;
    }

    public boolean sentBack() {
        return this.kind() == Kind.DUD && this.path != null && this.entityData.get(HANG) == 0;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, Kind.SHOT.ordinal());
        builder.define(MOTION, "");
        builder.define(HANG, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key) && this.level().isClientSide()) {
            this.path = MotionPath.load(BossSyncTags.decode(this.entityData.get(MOTION)));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.waiting() && (this.returnsTo == null || this.returnsTo.isRemoved())) {
            this.discard();
            return;
        }
        if (this.path != null) {
            double now = BossClock.now(this.level());
            Vec3 at = this.path.at(now);
            this.setDeltaMovement(at.subtract(this.position()));
            this.setPos(at);
            if (now >= this.path.endTime()) {
                this.arrive();
            }
        }
        if (this.level().isClientSide()) {
            this.trail();
            if (this.kind() != Kind.SHOT) {
                AntzillaEffects.follow(this);
            }
        }
    }

    @Override
    protected boolean isLocalClientAuthoritative() {
        return this.path != null || super.isLocalClientAuthoritative();
    }

    private void arrive() {
        this.path = null;
        if (this.level().isClientSide()) {
            return;
        }
        this.entityData.set(MOTION, "");
        if (this.returning) {
            if (this.returnsTo != null && this.returnsTo.isAlive()) {
                this.returnsTo.dudReturned();
            }
            this.discard();
        } else if (this.kind() != Kind.DUD) {
            this.discard();
        }
    }

    private void trail() {
        Kind kind = this.kind();
        if (kind == Kind.DUD && this.path == null) {
            if (this.random.nextInt(3) == 0) {
                this.level().addParticle(AntzillaEffects.smoke(), this.getX(), this.getY() + 0.6D, this.getZ(), 0.0D, 0.05D, 0.0D);
            }
            return;
        }
        if (!kind.rock()) {
            this.level().addParticle(AntzillaEffects.acid(), this.getX(), this.getY() + 0.3D, this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public boolean isPickable() {
        return this.waiting();
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (!this.waiting() || !(source.getEntity() instanceof Player) || this.returnsTo == null) {
            return false;
        }
        this.returning = true;
        Vec3 head = this.returnsTo.position().add(this.returnsTo.facing().scale(5.0D)).add(0.0D, HEAD_UP, 0.0D);
        this.entityData.set(HANG, 0);
        this.fly(MotionPath.from(BossClock.now(this.level()), this.position()).arc(RETURN_TICKS, head, MotionPath.Ease.IN, 2.0D).build());
        if (this.level() instanceof ServerLevel level) {
            new AntzillaEffects(level).broken(this.position().add(0.0D, ROCK_UP, 0.0D));
        }
        this.playSound(AntzillaSounds.CLANG.get(), 2.0F, 1.0F);
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }

    public enum Kind {
        SHOT,
        BIG_SHOT,
        METEOR,
        DUD;

        public boolean rock() {
            return this == METEOR || this == DUD;
        }

        public float size() {
            return switch (this) {
                case SHOT -> 0.8F;
                case BIG_SHOT -> 2.0F;
                case METEOR, DUD -> 1.6F;
            };
        }
    }
}
