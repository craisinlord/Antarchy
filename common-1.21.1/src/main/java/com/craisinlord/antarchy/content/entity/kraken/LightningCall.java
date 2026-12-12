package com.craisinlord.antarchy.content.entity.kraken;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class LightningCall extends KrakenAttack {
    static final double CRY_LENGTH = 3.0D;
    private static final double LOCK = 2.1D;
    private static final double TELL = 1.85D;
    private static final double FLYER_LOCK = 1.3D;
    private static final double STRIKE = LOCK + TELL;
    private static final double HOLD = 0.1D;
    private static final double LENGTH = STRIKE + 0.4D;
    private static final double RADIUS = 3.0D;
    private static final double PADDING = 0.4D;
    private static final float DAMAGE = 0.9F;
    private static final double KNOCKBACK = 0.5D;
    private static final double LIFT = 0.3D;
    private static final int[] CHARGES = {0, 14, 26, 35, 41};

    private final LivingEntity victim;
    private final Set<UUID> struck = new HashSet<>();
    @Nullable
    private Vec3 spot;
    private boolean cried;

    LightningCall(KrakenFight fight, LivingEntity victim) {
        super(fight);
        this.victim = victim;
    }

    static boolean underSky(LivingEntity entity) {
        return entity.level().canSeeSky(BlockPos.containing(entity.getEyePosition()).above());
    }

    @Override
    protected KrakenAction action() {
        return KrakenAction.NONE;
    }

    @Override
    protected double speed() {
        return 1.0D;
    }

    @Override
    protected void script() {
        this.until(LENGTH);
        if (!this.fight.busy()) {
            this.cried = true;
            this.boss.startAction(KrakenAction.CALL, this.fight.now(), 1.0F);
        }
        this.sound(AntarchySoundEvents.KRAKEN_ROAR.get(), 2.4F, 1.25F);
        for (int charge : CHARGES) {
            this.atTick(this.tick(0.0D) + charge, this::charge);
        }
        boolean flyer = this.victim.isFallFlying();
        this.at(flyer ? STRIKE - FLYER_LOCK : LOCK, () -> this.lock(flyer));
        this.at(STRIKE, this::strike);
    }

    private void charge() {
        if (this.fight.canHit(this.victim)) {
            this.soundAt(this.victim.position(), SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.2F, 1.0F + (float) this.time() * 0.25F);
        }
    }

    @Override
    protected void everyTick(long now) {
        if (this.spot == null && this.fight.canHit(this.victim)) {
            KrakenEffects.crackle(this.fight.level(), this.victim);
        }
        double time = this.time();
        if (this.spot != null && time >= STRIKE && time <= STRIKE + HOLD) {
            for (LivingEntity entity : this.fight.level().getEntitiesOfClass(LivingEntity.class, new AABB(this.spot, this.spot).inflate(RADIUS + 2.0D), this.fight::canHit)) {
                Vec3 middle = entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
                if (!this.struck.contains(entity.getUUID()) && middle.distanceTo(this.spot) < RADIUS + PADDING + entity.getBbWidth() * 0.5D) {
                    this.struck.add(entity.getUUID());
                    this.fight.hit(entity, DAMAGE, this.spot, KNOCKBACK, LIFT);
                }
            }
        }
    }

    private void lock(boolean flyer) {
        if (!this.fight.canHit(this.victim)) {
            this.finishNow();
            return;
        }
        Vec3 at = this.victim.position().add(0.0D, this.victim.getBbHeight() * 0.5D, 0.0D);
        if (flyer && this.victim.isFallFlying()) {
            at = at.add(this.fight.motionOf(this.victim).scale(FLYER_LOCK * KrakenFight.TICKS));
        }
        this.spot = at;
        this.soundAt(this.victim.position(), SoundEvents.TRIPWIRE_CLICK_ON, 1.8F, 1.1F);
    }

    private void strike() {
        if (this.spot == null) {
            return;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(this.fight.level());
        if (bolt != null) {
            bolt.moveTo(this.spot.x, this.spot.y - 1.0D, this.spot.z);
            bolt.setVisualOnly(true);
            this.fight.level().addFreshEntity(bolt);
        }
        this.soundAt(this.spot, SoundEvents.LIGHTNING_BOLT_THUNDER, 4.0F, 1.0F);
        KrakenEffects.splash(this.fight.level(), this.boss, this.spot, 3.0D);
        this.boss.shake(0.6F, 8);
    }

    @Override
    protected void stop() {
        if (this.cried && this.boss.action() == KrakenAction.CALL) {
            this.boss.endAction();
        }
    }
}
