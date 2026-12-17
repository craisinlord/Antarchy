package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.anthology.boss.MotionPath;
import com.craisinlord.antarchy.content.entity.HerculesBeetleEntity;
import java.util.function.IntConsumer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class HammerSwings {
    private static final int[] SMASHES = {60, 96, 132};
    private static final int TELL = 30;
    private static final double RADIUS = 3.0D;
    private static final double REACH = 6.9D;
    private static final double LONGEST_STEP = 8.5D;
    private static final int GRAB_TICK = 9;
    private static final int LENGTH = 162;

    private HammerSwings() {
    }

    static void schedule(HerculesAttack attack, HerculesFight fight, HerculesRockEntity rock, int jam, IntConsumer done) {
        HerculesBeetleEntity boss = fight.boss();
        boss.startAction(HerculesAction.HAMMER, attack.time(jam));
        Vec3 foot = rock.base();
        Vec3 face = foot.add(0.0D, 1.4D, 0.0D);
        fight.effects().knock(face, rock.block(5));
        fight.shake(face, 0.8F, 8);
        rock.jolt();
        fight.chooser().learn(HerculesChooser.Trick.ROCK);
        fight.chooser().wantRun();
        attack.at(jam + GRAB_TICK, () -> {
            rock.hold(6);
            boss.hold(rock);
            fight.lookAgain();
            fight.effects().burst(foot, 1.4D);
            boss.sound(AntarchySoundEvents.HERCULES_BEETLE_CRY.get(), 1.4F, 0.9F);
        });
        for (int i = 0; i < SMASHES.length; i++) {
            int blow = i;
            int strike = jam + SMASHES[i];
            attack.at(strike - TELL, () -> swing(attack, fight, rock, strike, blow));
        }
        attack.at(jam + LENGTH, () -> done.accept(jam + LENGTH));
    }

    private static void swing(HerculesAttack attack, HerculesFight fight, HerculesRockEntity rock, int strike, int blow) {
        HerculesBeetleEntity boss = fight.boss();
        Vec3 target = fight.aimSpot();
        Vec3 from = fight.spot();
        double angle = HerculesFight.flatDistance(from, target) < 1.0D ? fight.facing() : HerculesFight.angleTo(from, target);
        Vec3 to = fight.stepToward(angle, Mth.clamp(HerculesFight.flatDistance(from, target) - REACH, -7.0D, LONGEST_STEP));
        Vec3 landing = HerculesFight.off(to, angle, REACH, 0.0D);
        Vec3 spot = fight.floor().onGround(landing.x, landing.z);
        boolean last = blow == SMASHES.length - 1;
        fight.face(angle, 12.0F);
        fight.walk(to, attack.time(strike - TELL + 2), attack.time(strike - 11), MotionPath.Ease.SMOOTH);
        boss.sound(SoundEvents.WOODEN_DOOR_OPEN, 1.6F, 0.5F);
        fight.unmarked(spot, RADIUS, attack.time(strike - TELL), attack.time(strike), fight.slamDamage() * 1.2F, 1.2D, () -> {
            if (!last) {
                fight.raiseLedge(HerculesFight.off(spot, angle, -0.6D, 0.0D), angle);
            }
            fight.terrain().shred(spot, 2.8D, 3);
            fight.effects().burst(spot, 3.0D);
            fight.shake(spot, 0.8F, 9);
            if (last) {
                boss.hold(null);
                rock.setPos(spot.add(0.0D, 1.0D, 0.0D));
                rock.crumble();
            } else {
                rock.chip();
            }
            fight.lookAgain();
        });
    }
}
