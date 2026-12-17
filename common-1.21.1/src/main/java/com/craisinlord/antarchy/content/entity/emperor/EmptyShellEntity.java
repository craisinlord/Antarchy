package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class EmptyShellEntity extends Entity implements GeoEntity {
    private static final int LUNGES = 3;
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(EmptyShellEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation POSE = RawAnimation.begin().thenPlayAndHold("shell");
    private static final int OWNER_CHECK_TICKS = 20;
    private static final int OWNER_MISSING_LIMIT_TICKS = 600;
    private static final double CULL_MARGIN = 2.0D;
    private static final String OWNER_KEY = "Owner";
    private static final String STRUCK_KEY = "Struck";

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UUID owner;
    private int ownerMissingTicks;

    public EmptyShellEntity(EntityType<? extends EmptyShellEntity> type, Level level) {
        super(type, level);
    }

    @Nullable
    static EmptyShellEntity leaveBehind(ServerLevel level, EmperorScorpionEntity boss, Vec3 at) {
        EmptyShellEntity shell = AntarchyObjects.EMPEROR_SCORPION_SHELL.get().create(level);
        if (shell == null) {
            return null;
        }
        shell.moveTo(at.x, at.y, at.z, boss.yBodyRot, 0.0F);
        shell.owner = boss.getUUID();
        level.addFreshEntity(shell);
        return shell;
    }

    public int struck() {
        return this.entityData.get(STRUCK);
    }

    boolean takeLunge() {
        this.entityData.set(STRUCK, this.struck() + 1);
        return this.struck() >= LUNGES;
    }

    public void crumble() {
        if (this.isRemoved() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        BlockParticleOption stone = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.TUFF.defaultBlockState());
        level.sendParticles(stone, this.getX(), this.getY() + 1.2D, this.getZ(), 300, 1.8D, 0.7D, 1.8D, 0.25D);
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.6D, this.getZ(), 20, 1.8D, 0.3D, 1.8D, 0.06D);
        level.playSound(null, this.blockPosition(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.5F, 0.5F);
        this.discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level) || this.tickCount % OWNER_CHECK_TICKS != 0) {
            return;
        }
        Entity boss = this.owner == null ? null : level.getEntity(this.owner);
        this.ownerMissingTicks = boss == null ? this.ownerMissingTicks + OWNER_CHECK_TICKS : 0;
        if (this.owner == null || this.ownerMissingTicks > OWNER_MISSING_LIMIT_TICKS
                || boss instanceof EmperorScorpionEntity reset && reset.stage() < EmperorScorpionEntity.LAST_STAGE) {
            this.crumble();
        } else if (boss instanceof EmperorScorpionEntity emperor) {
            emperor.setShell(this);
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(CULL_MARGIN);
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && source.getDirectEntity() != null) {
            this.playSound(SoundEvents.DEEPSLATE_HIT, 1.0F, 0.6F);
        }
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STRUCK, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.owner = tag.hasUUID(OWNER_KEY) ? tag.getUUID(OWNER_KEY) : null;
        this.entityData.set(STRUCK, tag.getInt(STRUCK_KEY));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.owner != null) {
            tag.putUUID(OWNER_KEY, this.owner);
        }
        tag.putInt(STRUCK_KEY, this.struck());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "pose", 0, state -> state.setAndContinue(POSE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
