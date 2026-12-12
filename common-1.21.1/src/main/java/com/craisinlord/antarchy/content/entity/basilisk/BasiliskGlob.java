package com.craisinlord.antarchy.content.entity.basilisk;

import com.craisinlord.antarchy.content.damage.AntarchyDamageSources;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class BasiliskGlob {
    static final int VENOM = 0x7EA02A;
    private static final DustParticleOptions BODY = new DustParticleOptions(new Vector3f(0.49F, 0.63F, 0.16F), 1.6F);
    private static final DustParticleOptions DARK = new DustParticleOptions(new Vector3f(0.30F, 0.42F, 0.09F), 1.1F);
    private static final double HIT_RADIUS = 0.9D;
    static final double CLOUD_RADIUS = 2.0D;
    static final int CLOUD_TICKS = 80;

    private final Vec3 from;
    private final Vec3 to;
    private final int flight;
    private final double arc;
    private int age;
    private boolean done;

    BasiliskGlob(Vec3 from, Vec3 to) {
        this.from = from;
        this.to = to;
        double distance = from.subtract(to).horizontalDistance();
        this.flight = Math.max(20, Mth.ceil(10.0D + distance * 0.7D));
        this.arc = 1.5D + distance * 0.18D;
    }

    boolean done() {
        return this.done;
    }

    private Vec3 at(double tick) {
        double part = Mth.clamp(tick / this.flight, 0.0D, 1.0D);
        Vec3 straight = this.from.lerp(this.to, part);
        return straight.add(0.0D, 4.0D * this.arc * part * (1.0D - part), 0.0D);
    }

    void tick(ServerLevel level, BasiliskEntity owner, float damage) {
        if (this.done) {
            return;
        }
        Vec3 before = this.at(this.age);
        this.age++;
        Vec3 now = this.at(this.age);
        level.sendParticles(BODY, now.x, now.y, now.z, 4, 0.12D, 0.12D, 0.12D, 0.0D);
        level.sendParticles(DARK, before.x, before.y, before.z, 1, 0.05D, 0.05D, 0.05D, 0.0D);

        HitResult wall = level.clip(new ClipContext(before, now, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, owner));
        if (wall.getType() != HitResult.Type.MISS) {
            this.land(level, owner, wall.getLocation());
            return;
        }
        List<LivingEntity> struck = level.getEntitiesOfClass(LivingEntity.class, new AABB(now, now).inflate(HIT_RADIUS),
                entity -> entity != owner && entity.isAlive() && owner.canAttack(entity) && !(entity instanceof Player player && (player.isCreative() || player.isSpectator())));
        if (!struck.isEmpty()) {
            for (LivingEntity entity : struck) {
                if (entity.hurt(AntarchyDamageSources.basiliskBite(level, owner), damage)) {
                    entity.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 1), owner);
                }
            }
            this.land(level, owner, now);
            return;
        }
        if (this.age >= this.flight) {
            this.land(level, owner, now);
        }
    }

    private void land(ServerLevel level, BasiliskEntity owner, Vec3 where) {
        this.done = true;
        level.sendParticles(BODY, where.x, where.y + 0.2D, where.z, 24, 0.5D, 0.2D, 0.5D, 0.0D);
        level.sendParticles(ParticleTypes.ITEM_SLIME, where.x, where.y + 0.2D, where.z, 10, 0.4D, 0.1D, 0.4D, 0.05D);
        level.playSound(null, where.x, where.y, where.z, SoundEvents.SPLASH_POTION_BREAK, SoundSource.HOSTILE, 0.7F, 0.7F);
        AreaEffectCloud cloud = new AreaEffectCloud(level, where.x, where.y, where.z);
        cloud.setOwner(owner);
        cloud.setRadius((float) CLOUD_RADIUS);
        cloud.setRadiusOnUse(0.0F);
        cloud.setRadiusPerTick(0.0F);
        cloud.setWaitTime(0);
        cloud.setDuration(CLOUD_TICKS);
        cloud.setPotionContents(new PotionContents(Optional.empty(), Optional.of(VENOM),
                List.of(new MobEffectInstance(MobEffects.POISON, 60, 0))));
        level.addFreshEntity(cloud);
    }
}
