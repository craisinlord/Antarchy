package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.config.AntarchySettings;
import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class BombDrop {
    private static final int RISE_TICKS = 18;
    private static final double RISE_SPEED = 2.4D;
    private static final int FALL_TICKS = 17;
    private static final double FALL_SPEED = 2.3D;
    private static final double BIG_RADIUS = 4.0D;

    private BombDrop() {
    }

    static void fire(ToreterrorFight fight, Vec3 muzzle, float scale) {
        long now = fight.now();
        boolean big = scale > 2.0F;
        fight.bomb(MotionPath.from(now, muzzle).to(RISE_TICKS, muzzle.add(0.0D, RISE_TICKS * RISE_SPEED, 0.0D), MotionPath.Ease.LINEAR).build(), scale);
        fight.effects().puff(muzzle.add(0.0D, 0.4D, 0.0D), scale, big ? 12 : 5);
        fight.boss().sound(AntarchySoundEvents.WATER_CANNON_FIRE.get(), big ? 2.5F : 1.5F, big ? 0.55F : 0.75F + fight.random().nextFloat() * 0.1F);
    }

    static void land(ToreterrorFight fight, GroundMark mark, float scale) {
        Vec3 spot = mark.center();
        double radius = mark.first();
        boolean big = radius > BIG_RADIUS;
        Vec3 rest = spot.add(0.0D, scale * 0.5D, 0.0D);
        float damage = (big ? ToreterrorDamage.BIG_BOMB : ToreterrorDamage.SMALL_BOMB).amount();
        fight.strike(new ToreterrorStrike(mark, ToreterrorStrike.Source.WATER, damage, AntarchySettings.waterBombKnockback() * 0.6D, 0.0D, () -> {
            fight.effects().splash(spot, radius);
            fight.level().playSound(null, spot.x, spot.y, spot.z, AntarchySoundEvents.TORETERROR_SPLASH.get(),
                    fight.boss().getSoundSource(), big ? 2.8F : 1.1F, big ? 0.65F : 1.0F + fight.random().nextFloat() * 0.2F);
            if (big) {
                fight.boss().shake(0.7F, 10);
            }
        }));
        fight.cue(mark.strike() - FALL_TICKS, () -> {
            fight.bomb(MotionPath.from(fight.now(), rest.add(0.0D, FALL_TICKS * FALL_SPEED, 0.0D)).to(FALL_TICKS, rest, MotionPath.Ease.LINEAR).build(), scale);
            fight.level().playSound(null, spot.x, spot.y + 4.0D, spot.z, AntarchySoundEvents.TORETERROR_FALL.get(), fight.boss().getSoundSource(), big ? 2.2F : 0.6F, big ? 1.1F : 1.5F);
        });
    }
}
