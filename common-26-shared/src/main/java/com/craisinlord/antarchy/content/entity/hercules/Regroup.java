package com.craisinlord.antarchy.content.entity.hercules;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.boss.DryLanding;
import com.craisinlord.antarchy.content.entity.hercules.HerculesPath.Knot;
import com.craisinlord.anthology.boss.ground.GroundSurface;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class Regroup extends HerculesAttack {
    private static final double ROOM = 2.5D;
    private static final int HEADROOM = 5;
    private static final double SPEED = 0.8D;
    private static final int SHORTEST_FLIGHT = 26;
    private static final int LONGEST_FLIGHT = 80;
    private static final int KNOTS = 6;
    private static final int LEAVE = 18;
    private static final int FLY_FROM = 26;
    private static final int UNDER = 31;
    private static final int BURST = UNDER + 34;
    private static final int RUMBLE = 26;
    private static final double DROP_SPEED = 0.5D;
    private static final int SHORTEST_DROP = 6;
    private static final double DEEPEST_DROP = 24.0D;

    Regroup(HerculesFight fight) {
        super(fight);
    }

    @Override
    boolean prepare() {
        LivingEntity target = this.boss.getTarget();
        if (target == null) {
            return false;
        }
        if (this.boss.onGround() && !this.boss.isFlying() && !this.boss.isInWater()) {
            return this.digTo(target, 0);
        }
        DryLanding.Arc arc = DryLanding.route(this.boss, target.position(), ROOM, HEADROOM);
        if (arc == null && this.boss.isInWater()) {
            arc = DryLanding.route(this.boss, this.boss.position(), ROOM, HEADROOM);
        }
        if (arc == null) {
            return this.dropAndDig(target);
        }
        this.fly(arc);
        return true;
    }

    private boolean dropAndDig(LivingEntity target) {
        Vec3 here = this.boss.position();
        double ground = this.groundBelow(here);
        if (Double.isNaN(ground)) {
            return false;
        }
        int down = Math.max(SHORTEST_DROP, Mth.ceil((here.y - ground) / DROP_SPEED));
        if (!this.digTo(target, down + 2)) {
            return false;
        }
        Vec3 landing = new Vec3(here.x, ground, here.z);
        this.at(0, this.boss::foldWings);
        this.act(0, HerculesAction.FLY, 0);
        this.at(0, () -> this.boss.follow(HerculesPath.flight(this.time(0), Vec3.ZERO, List.of(new Knot(0.0D, here), new Knot(down, landing)))));
        this.at(down, () -> {
            this.boss.stay();
            this.fight.effects().burst(landing, 1.6D);
        });
        return true;
    }

    private double groundBelow(Vec3 here) {
        for (double y = here.y; y >= here.y - DEEPEST_DROP; y -= GroundSurface.REACH_DOWN) {
            double ground = GroundSurface.height(this.fight.level(), Mth.floor(here.x), Mth.floor(here.z), y);
            if (!Double.isNaN(ground)) {
                boolean dry = this.fight.level().getFluidState(BlockPos.containing(here.x, ground + 0.01D, here.z)).isEmpty();
                return dry && ground <= here.y + 1.0D ? ground : Double.NaN;
            }
        }
        return Double.NaN;
    }

    private boolean digTo(LivingEntity target, int from) {
        Vec3 spot = DryLanding.spot(this.fight.level(), target.position(), ROOM, HEADROOM);
        if (spot == null) {
            return false;
        }
        this.dig(spot, from);
        return true;
    }

    private void fly(DryLanding.Arc arc) {
        boolean aloft = this.boss.isFlying();
        int leave = aloft ? 0 : LEAVE;
        int land = leave + Math.clamp(Mth.ceil(arc.length() / SPEED), SHORTEST_FLIGHT, LONGEST_FLIGHT);
        this.at(0, this.boss::foldWings);
        this.act(0, aloft ? HerculesAction.FLY : HerculesAction.TAKE_OFF, 0);
        if (!aloft) {
            this.act(FLY_FROM, HerculesAction.FLY, 0);
        }
        this.at(0, () -> {
            this.boss.follow(HerculesPath.flight(this.time(0), Vec3.ZERO, List.of(new Knot(0.0D, arc.from()), new Knot(1.0D, arc.from()))));
            this.boss.soundAlong(AntarchySoundEvents.HERCULES_BEETLE_FLY.get(), 2.2F, 0.6F);
        });
        List<Knot> knots = new ArrayList<>();
        for (int i = 0; i <= KNOTS; i++) {
            double part = (double) i / KNOTS;
            knots.add(new Knot(part * (land - leave), arc.at(part)));
        }
        this.at(leave, () -> this.boss.follow(HerculesPath.flight(this.time(leave), Vec3.ZERO, knots)));
        this.each(leave, land, tick -> {
            LivingEntity target = this.boss.getTarget();
            Vec3 toward = target == null ? arc.to() : target.position();
            this.fight.face(HerculesFight.angleTo(this.boss.position(), toward), 10.0F);
        });
        this.at(land, () -> {
            this.boss.stay();
            this.fight.effects().burst(arc.to(), 2.2D);
            this.fight.shake(arc.to(), 0.6F, 8);
        });
        this.act(land + 1, HerculesAction.STANCE, 0);
        this.finish(land + 12);
    }

    private void dig(Vec3 spot, int from) {
        int under = from + UNDER;
        int burst = from + BURST;
        BurrowAttack.dive(this, this.fight, from);
        this.at(under, () -> this.boss.startAction(HerculesAction.UNDER, this.time(under)));
        this.each(burst - RUMBLE, burst - 4, tick -> {
            if (tick % 4 == 0) {
                this.fight.effects().bump(HerculesFight.off(spot, this.fight.random().nextDouble() * 6.28D, this.fight.random().nextDouble() * 2.6D, 0.0D));
                this.fight.shake(spot, 0.12F, 5);
            }
        });
        this.at(burst - RUMBLE, () -> this.boss.soundAt(spot, SoundEvents.WARDEN_DIG, 1.6F, 0.6F));
        this.at(burst - 2, () -> {
            LivingEntity target = this.boss.getTarget();
            this.boss.arriveAt(spot, target == null ? this.fight.facing() : HerculesFight.angleTo(spot, target.position()));
            this.boss.startAction(HerculesAction.ERUPT, this.time(burst - 2));
        });
        this.at(burst, () -> {
            this.fight.effects().burst(spot, 3.0D);
            this.fight.shake(spot, 0.8F, 12);
        });
        this.finish(burst + 36);
    }

    private void finish(int tick) {
        this.at(tick, this.fight::lookAgain);
        this.endAt(tick);
    }
}
