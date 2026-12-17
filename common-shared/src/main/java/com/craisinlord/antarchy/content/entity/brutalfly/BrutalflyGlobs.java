package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class BrutalflyGlobs {
    static final double PUDDLE = 2.7D;
    static final double SPLASH = 2.0D;
    private static final double SPLASH_HOLD = 0.15D;
    static final double SHOT_FLASH = 0.45D;
    static final double SHOT_RELEASE = 0.45D;
    static final double SHOT_FALL = 0.95D;
    static final double DROP_LEAD = 0.29D;
    private static final double POISON_SECONDS = 6.0D;
    private static final double STICKY_SECONDS = 10.0D;
    private static final double SHADOW_START = 0.6D;
    private static final double TAIL_BEHIND = 5.0D;
    private static final double TAIL_UP = 2.0D;

    private BrutalflyGlobs() {
    }

    static void glob(BrutalflyAttack attack, Supplier<Vec3> from, Vec3 spot, double fire, double land, BrutalflyOrbEntity.Variant variant) {
        attack.at(fire, () -> {
            Vec3 start = from.get();
            boolean sticky = variant == BrutalflyOrbEntity.Variant.STICKY;
            attack.sound(AntarchySoundEvents.BRUTALFLY_SPIT.get(), 2.5F, sticky ? 0.8F : 1.0F);
            attack.fight.effects().spray(start, sticky);
            attack.fight.lob(start, spot, variant, attack.tick(fire), attack.tick(land));
            attack.fight.draw(GroundMark.shadow(spot, SHADOW_START, PUDDLE, attack.tick(fire), attack.tick(land), -1));
            GroundMark splash = attack.circle(spot, SPLASH, land, land, SPLASH_HOLD);
            attack.fight.strike(new BrutalflyStrike(splash, BrutalflyStrike.Kind.SPLASH, null));
            GroundMark puddle = attack.circle(spot, PUDDLE, land, land, sticky ? STICKY_SECONDS : POISON_SECONDS);
            BrutalflyStrike.Kind kind = sticky ? BrutalflyStrike.Kind.STICKY : BrutalflyStrike.Kind.POISON;
            attack.fight.strike(new BrutalflyStrike(puddle, kind, () -> {
                attack.fight.level().playSound(null, spot.x, spot.y, spot.z, sticky ? BrutalflySounds.GLOP : BrutalflySounds.SPLAT,
                        attack.boss.getSoundSource(), 2.0F, sticky ? 0.7F : 0.8F);
                attack.fight.effects().splat(spot, sticky);
            }));
        });
    }

    static double airShot(BrutalflyAttack attack, double lock, BrutalflyOrbEntity.Variant variant, @Nullable List<Vec3> spots) {
        double release = lock + SHOT_RELEASE;
        attack.at(lock - SHOT_FLASH, () -> charge(attack, variant, 1.0F));
        attack.at(lock, () -> {
            charge(attack, variant, 1.4F);
            LivingEntity quarry = attack.quarry();
            Vec3 spot = attack.fight.onFloor(quarry == null ? attack.local(10.0D, 0.0D) : quarry.position());
            if (spots != null) {
                spots.add(spot);
            }
            glob(attack, () -> tail(attack), spot, release, release + SHOT_FALL, variant);
        });
        attack.overlay(BrutalflyOverlay.DROP, release - DROP_LEAD);
        return release;
    }

    static void bomb(BrutalflyAttack attack, double release, double fall, Vec3 spot, BrutalflyOrbEntity.Variant variant) {
        attack.at(release - SHOT_FLASH, () -> charge(attack, variant, 1.2F));
        attack.overlay(BrutalflyOverlay.DROP, release - DROP_LEAD);
        glob(attack, () -> tail(attack), spot, release, release + fall, variant);
    }

    static Vec3 tail(BrutalflyAttack attack) {
        return attack.boss.position().add(0.0D, TAIL_UP, 0.0D).subtract(attack.boss.facing().scale(TAIL_BEHIND));
    }

    private static void charge(BrutalflyAttack attack, BrutalflyOrbEntity.Variant variant, float pitch) {
        Vec3 at = tail(attack);
        attack.sound(BrutalflySounds.CHARGE, 2.0F, pitch);
        attack.fight.effects().charge(at, variant == BrutalflyOrbEntity.Variant.STICKY);
    }
}
