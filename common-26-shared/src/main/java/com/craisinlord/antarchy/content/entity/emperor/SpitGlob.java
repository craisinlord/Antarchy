package com.craisinlord.antarchy.content.entity.emperor;

import com.craisinlord.antarchy.content.util.BlockSounds;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.anthology.boss.ground.GroundMark;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

final class SpitGlob {
    private static final double RELEASE = 0.75D;
    private static final double LATER = 0.4D;
    private static final double MUZZLE_HEIGHT = 6.2D;
    private static final double MUZZLE_AHEAD = 2.6D;
    private static final double ARC = 2.2D;

    private SpitGlob() {
    }

    static void launch(EmperorAttack attack, Vec3 at, double angle, double radius, double beat, double tell, double hold) {
        double land = beat + LATER;
        GroundMark pool = attack.circle(at, radius, beat - tell, land, hold - LATER);
        if (!attack.fight.staysFair(pool)) {
            return;
        }
        GroundMark mark = attack.circle(at, radius, beat - tell, land, 0.0D);
        attack.fight.strike(new EmperorStrike(mark, EmperorStrike.Kind.SPIT, () -> {
            attack.fight.effects().splash(at, radius);
            attack.fight.effects().slam(at, 0.5D);
            attack.boss.level().playSound(null, at.x, at.y, at.z, BlockSounds.vanilla("block.slime_block.break"), attack.boss.getSoundSource(), 1.2F, 0.7F);
        }));
        attack.fight.strike(new EmperorStrike(pool, EmperorStrike.Kind.POOL, null));
        attack.at(beat - RELEASE, () -> {
            long now = attack.fight.now();
            long flight = Math.max(1L, attack.tick(land) - now);
            Vec3 muzzle = EmperorFight.off(attack.ground(), attack.boss.facingAngle(), MUZZLE_AHEAD).add(0.0D, MUZZLE_HEIGHT, 0.0D);
            VenomGlobEntity glob = VenomGlobEntity.launch(attack.fight.level(), attack.boss,
                    MotionPath.from(now, muzzle).arc(flight, at.add(0.0D, 0.3D, 0.0D), MotionPath.Ease.LINEAR, ARC).build(), attack.tick(land));
            if (glob != null) {
                attack.fight.addProp(glob);
            }
            attack.sound(SoundEvents.LLAMA_SPIT, 1.6F, 0.6F);
        });
    }
}
