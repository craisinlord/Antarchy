package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.entity.EmperorScorpionEntity;
import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.antarchy.content.util.BlockSounds;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class EmptyShellEntity extends Entity implements GeoEntity {
    private static final int LUNGES = 3;
    private static final EntityDataAccessor<Integer> STRUCK = SynchedEntityData.defineId(EmptyShellEntity.class, EntityDataSerializers.INT);
    private static final RawAnimation POSE = RawAnimation.begin().thenPlayAndHold("shell");
    private static final int OWNER_CHECK_TICKS = 20;
    private static final int OWNER_MISSING_LIMIT_TICKS = 600;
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
        EmptyShellEntity shell = AntarchyObjects.EMPEROR_SCORPION_SHELL.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (shell == null) {
            return null;
        }
        shell.snapTo(at.x, at.y, at.z, boss.yBodyRot, 0.0F);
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
        level.playSound(null, this.blockPosition(), BlockSounds.vanilla("block.deepslate.break"), SoundSource.HOSTILE, 2.5F, 0.5F);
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
    public boolean canBeCollidedWith(@Nullable Entity other) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel serverLevel, DamageSource source, float amount) {
        if (!this.level().isClientSide() && source.getDirectEntity() != null) {
            this.playSound(BlockSounds.vanilla("block.deepslate.hit"), 1.0F, 0.6F);
        }
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return EntityMotionSync.UNPUSHED;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STRUCK, 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        CompoundTag tag = input.read("EmptyShellData", CompoundTag.CODEC).orElseGet(CompoundTag::new);
        this.owner = tag.read(OWNER_KEY, UUIDUtil.CODEC).orElse(null);
        this.entityData.set(STRUCK, tag.getIntOr(STRUCK_KEY, 0));
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        CompoundTag tag = new CompoundTag();
        if (this.owner != null) {
            tag.store(OWNER_KEY, UUIDUtil.CODEC, this.owner);
        }
        tag.putInt(STRUCK_KEY, this.struck());
        output.store("EmptyShellData", CompoundTag.CODEC, tag);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<EmptyShellEntity>("pose", 0, state -> state.setAndContinue(POSE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
