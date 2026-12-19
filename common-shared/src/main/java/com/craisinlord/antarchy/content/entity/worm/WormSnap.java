package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.WormEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

final class WormSnap {
    private static final double DIG_SPEED = 0.27D;
    private static final double SNAP = 1.1D;
    private static final double CLOSE = 1.2D;
    private static final double REACH = 1.7D;
    private static final double DIVE = 1.5D;
    private static final int TURN = 24;
    private static final int AIMED = 12;
    private static final int BITE = 18;
    private static final int BITTEN = 21;

    private final WormHunt hunt;
    private final WormEntity worm;

    WormSnap(WormHunt hunt, WormEntity worm) {
        this.hunt = hunt;
        this.worm = worm;
    }

    void tick() {
        int clock = this.worm.actTicks();
        switch (this.worm.act()) {
            case SURFACE -> this.tickSurface();
            case BURIED -> this.tickBuried();
            case POP -> {
                if (clock <= AIMED) {
                    this.hunt.aim();
                }
                if (clock == BITE - 1) {
                    this.hunt.sound(AntarchySoundEvents.MOLEWORM_ATTACK.get(), 1.2F, 1.0F);
                }
                if (clock >= BITE && clock <= BITTEN) {
                    this.hunt.strikeLine(0.0D, SNAP, 0.4D, 1.5D, this.hunt.damage());
                }
                if (clock >= WormAct.POP.ticks) {
                    this.hunt.rest = 30 + this.worm.getRandom().nextInt(20);
                    this.worm.setAct(WormAct.BURIED);
                }
            }
            case DUCK -> {
                if (clock >= WormAct.DUCK.ticks) {
                    this.hunt.rest = 40;
                    this.hunt.goUnder(DIVE);
                }
            }
            case SINK, RISE -> {
            }
            default -> this.hunt.surface();
        }
    }

    void duck() {
        if (this.worm.act() == WormAct.POP) {
            this.hunt.sound(AntarchySoundEvents.MOLEWORM_DIG.get(), 1.0F, 0.9F);
            this.worm.setAct(WormAct.DUCK);
        }
    }

    private void tickSurface() {
        if (!this.worm.onGround() || this.worm.isInWater()) {
            return;
        }
        Vec3 here = this.hunt.loamHere();
        if (here != null) {
            this.hunt.enter(here);
        } else if (this.worm.getTarget() == null) {
            this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, !this.hunt.goHome());
        }
    }

    private void tickBuried() {
        if (this.hunt.find(this.worm.position()) == null) {
            this.hunt.surface();
            return;
        }
        Vec3 noise = this.hunt.noise;
        if (noise == null) {
            this.hunt.wander();
            return;
        }
        double far = this.hunt.flatDistance(noise);
        if (far > CLOSE && this.hunt.dig(noise, DIG_SPEED) || far > REACH) {
            return;
        }
        if (this.hunt.rest > 0 || !this.hunt.isLevel(noise) || !this.isMyTurn(noise)) {
            return;
        }
        if (far > 0.4D) {
            this.worm.face(this.hunt.yawTo(noise));
        }
        this.hunt.struck.clear();
        this.hunt.sound(AntarchySoundEvents.MOLEWORM_AMBIENT.get(), 1.6F, 0.9F);
        this.hunt.sound(this.worm.dirtSound(), 1.6F, 0.7F);
        this.worm.setAct(WormAct.POP);
    }

    private boolean isMyTurn(Vec3 noise) {
        for (WormEntity other : this.worm.level().getEntitiesOfClass(WormEntity.class, this.worm.getBoundingBox().inflate(16.0D))) {
            if (other != this.worm && (other.act() == WormAct.POP && other.actTicks() < TURN
                    || other.act().isAmbush() && other.distanceToSqr(noise) < 36.0D)) {
                return false;
            }
        }
        return true;
    }
}
