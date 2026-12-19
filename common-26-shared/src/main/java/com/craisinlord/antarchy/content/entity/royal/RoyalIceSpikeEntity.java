package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchyObjects;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEcho;
import com.craisinlord.antarchy.content.glimmerecho.GlimmerEchoes;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordAbilities;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class RoyalIceSpikeEntity extends Entity implements GeoEntity, GlimmerEcho {
    private static final RawAnimation SPIKE_ANIMATION = RawAnimation.begin().thenPlay("animation");
    private static final String ANIMATION_CONTROLLER = "ice_spike";
    private static final EntityDataAccessor<Boolean> GLIMMER_ECHO =
            SynchedEntityData.defineId(RoyalIceSpikeEntity.class,
                    EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> UPSIDE_DOWN =
            SynchedEntityData.defineId(RoyalIceSpikeEntity.class,
                    EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private boolean impacted;
    @Nullable
    private UUID ownerId;
    @Nullable
    private Set<UUID> sharedHits;
    private float customImpactDamage = -1.0F;
    private double customImpactRadius = 2.2D;
    private int customFreezeTicks = 100;
    private int customSlowTicks;
    private int customSlowAmplifier;
    private double customKnockup = 0.35D;

    public RoyalIceSpikeEntity(EntityType<? extends RoyalIceSpikeEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static RoyalIceSpikeEntity create(ServerLevel level, Vec3 position) {
        RoyalIceSpikeEntity spike = new RoyalIceSpikeEntity(AntarchyObjects.ROYAL_ICE_SPIKE.get(), level);
        spike.setPos(position.x, position.y, position.z);
        return spike;
    }

    public static RoyalIceSpikeEntity create(ServerLevel level, Vec3 position, LivingEntity owner) {
        RoyalIceSpikeEntity spike = create(level, position);
        spike.ownerId = owner.getUUID();
        GlimmerEchoes.markSummon(owner, spike);
        return spike;
    }

    public static RoyalIceSpikeEntity create(ServerLevel level, Vec3 position, LivingEntity owner,
            float damage, double radius, int freezeTicks, int slowTicks, int slowAmplifier) {
        RoyalIceSpikeEntity spike = create(level, position, owner);
        spike.customImpactDamage = damage;
        spike.customImpactRadius = radius;
        spike.customFreezeTicks = freezeTicks;
        spike.customSlowTicks = slowTicks;
        spike.customSlowAmplifier = slowAmplifier;
        spike.customKnockup = 0.1D;
        return spike;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(GLIMMER_ECHO, false);
        builder.define(UPSIDE_DOWN, false);
    }

    public void shareHits(Set<UUID> hits) {
        this.sharedHits = hits;
    }

    public boolean isUpsideDown() {
        return this.entityData.get(UPSIDE_DOWN);
    }

    public void setUpsideDown(boolean upsideDown) {
        this.entityData.set(UPSIDE_DOWN, upsideDown);
    }

    private double up() {
        return this.isUpsideDown() ? -1.0D : 1.0D;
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
    public void tick() {
        super.tick();
        if (this.tickCount == 1) {
            this.triggerAnim(ANIMATION_CONTROLLER, "emerge");
        }
        if (!this.level().isClientSide() && this.tickCount == 6 && !this.impacted) {
            this.impacted = true;
            this.impact((ServerLevel) this.level());
        }
        if (!this.level().isClientSide() && this.tickCount > 110) {
            this.discard();
        }
        if (this.level().isClientSide() && this.tickCount < 10) {
            this.level().addParticle(GlimmerEchoes.particle(this, ParticleTypes.SNOWFLAKE), this.getX(), this.getY() + this.tickCount * 0.4D * this.up(), this.getZ(), 0.0D, 0.03D * this.up(), 0.0D);
        }
    }

    private void impact(ServerLevel level) {
        Entity owner = this.ownerId == null ? null : level.getEntity(this.ownerId);
        DamageSource source = owner instanceof LivingEntity livingOwner && !(owner instanceof Player)
                ? this.damageSources().source(DamageTypes.MOB_ATTACK, this, livingOwner) : this.damageSources().magic();
        if (this.ownerId != null && owner == null) {
            return;
        }
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(this.blockPosition()).inflate(this.customImpactRadius), entity -> entity.isAlive()
                        && entity.distanceToSqr(this.position()) <= this.customImpactRadius * this.customImpactRadius
                        && canHitOwnerTarget(owner, entity))) {
            if (this.sharedHits != null && !this.sharedHits.add(living.getUUID())) {
                continue;
            }
            float damage = this.customImpactDamage >= 0.0F ? this.customImpactDamage
                    : (float) AntarchySettings.kingIceSpikeDamage();
            boolean hit = owner instanceof Player player && this.customImpactDamage >= 0.0F
                    ? RoyalGuardianSwordAbilities.applySecondaryDamage(player, living, damage)
                    : living.hurtServer(level, source, damage);
            if (!hit) {
                continue;
            }
            living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze() + 60, living.getTicksFrozen() + this.customFreezeTicks));
            if (this.customSlowTicks > 0) {
                living.addEffect(new MobEffectInstance(
                        MobEffects.SLOWNESS, this.customSlowTicks, this.customSlowAmplifier));
            }
            living.setDeltaMovement(living.getDeltaMovement().add(0.0D, this.customKnockup, 0.0D));
            living.needsSync = true;
        }
        level.sendParticles(GlimmerEchoes.particle(this, ParticleTypes.SNOWFLAKE), this.getX(), this.getY() + 1.5D * this.up(), this.getZ(), 25, 1.5D, 1.0D, 1.5D, 0.04D);
    }

    private boolean canHitOwnerTarget(@Nullable Entity owner, LivingEntity target) {
        if (owner == null) {
            return this.ownerId == null;
        }
        if (target == owner || target.isAlliedTo(owner) || owner.isAlliedTo(target)) {
            return false;
        }
        if (owner instanceof Player player) {
            return RoyalGuardianSwordAbilities.canDamageTarget(player, target, false);
        }
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (!this.isInvulnerableToBase(source)) {
            this.markHurt();
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput tag) {
        this.impacted = tag.getBooleanOr("Impacted", false);
        this.setUpsideDown(tag.getBooleanOr("UpsideDown", false));
        this.setGlimmerEcho(tag.getBooleanOr(GlimmerEchoes.SAVE_KEY, false));
        tag.read("Owner", UUIDUtil.CODEC).ifPresent(id -> this.ownerId = id);
        if (tag.read("CustomImpactDamage", Codec.FLOAT).isPresent()) {
            this.customImpactDamage = tag.getFloatOr("CustomImpactDamage", 0.0F);
            this.customImpactRadius = tag.getDoubleOr("CustomImpactRadius", 0.0D);
            this.customFreezeTicks = tag.getIntOr("CustomFreezeTicks", 0);
            this.customSlowTicks = tag.getIntOr("CustomSlowTicks", 0);
            this.customSlowAmplifier = tag.getIntOr("CustomSlowAmplifier", 0);
            this.customKnockup = tag.getDoubleOr("CustomKnockup", 0.0D);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput tag) {
        tag.putBoolean("Impacted", this.impacted);
        tag.putBoolean("UpsideDown", this.isUpsideDown());
        tag.putBoolean(GlimmerEchoes.SAVE_KEY, this.isGlimmerEcho());
        if (this.ownerId != null) {
            tag.store("Owner", UUIDUtil.CODEC, this.ownerId);
        }
        if (this.customImpactDamage >= 0.0F) {
            tag.putFloat("CustomImpactDamage", this.customImpactDamage);
            tag.putDouble("CustomImpactRadius", this.customImpactRadius);
            tag.putInt("CustomFreezeTicks", this.customFreezeTicks);
            tag.putInt("CustomSlowTicks", this.customSlowTicks);
            tag.putInt("CustomSlowAmplifier", this.customSlowAmplifier);
            tag.putDouble("CustomKnockup", this.customKnockup);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RoyalIceSpikeEntity>(ANIMATION_CONTROLLER, 0, state -> PlayState.STOP)
                .triggerableAnim("emerge", SPIKE_ANIMATION));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
