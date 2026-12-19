package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.WormEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class WormGrub {
    private static final double TOO_CLOSE = 3.0D;
    private static final double SAFE = 8.0D;
    private static final double FELT = 16.0D;
    private static final double FLEE = 1.05D;
    private static final int RUN = 24;
    private static final int GIVE_UP = 100;
    private static final float[] WAYS = {0.0F, 35.0F, -35.0F, 70.0F, -70.0F, 110.0F, -110.0F};

    private final WormHunt hunt;
    private final WormEntity worm;
    private Vec3 fright = Vec3.ZERO;
    private int panic;
    private int hidden;

    WormGrub(WormHunt hunt, WormEntity worm) {
        this.hunt = hunt;
        this.worm = worm;
    }

    boolean isScared() {
        return this.panic > 0;
    }

    void scare(Vec3 from) {
        this.fright = from;
        if (this.panic > 0 || this.worm.act() != WormAct.SURFACE) {
            return;
        }
        this.panic = 1;
        this.hunt.sound(AntarchySoundEvents.MOLEWORM_HURT.get(), 1.0F, 1.1F);
        for (WormEntity other : this.worm.level().getEntitiesOfClass(WormEntity.class, this.worm.getBoundingBox().inflate(TOO_CLOSE))) {
            if (other.getGrowthStage() == WormEntity.GrowthStage.SMALL) {
                other.hunt().grub().scare(from);
            }
        }
    }

    boolean watch() {
        if (this.worm.act() == WormAct.SURFACE && this.panic == 0) {
            Player near = this.near(TOO_CLOSE);
            if (near != null) {
                this.scare(near.position());
            }
        }
        return this.isScared();
    }

    void tick() {
        switch (this.worm.act()) {
            case SURFACE -> this.tickSurface();
            case BURIED -> {
                this.panic = 0;
                int clock = this.worm.actTicks();
                if (clock <= 1) {
                    this.hidden = 200 + this.worm.getRandom().nextInt(200);
                }
                if (this.hunt.find(this.worm.position()) == null) {
                    this.hunt.surface();
                } else if (clock >= this.hidden && clock % 10 == 0 && this.near(SAFE) == null) {
                    this.worm.setAct(WormAct.RISE);
                }
            }
            case SINK, RISE -> {
            }
            default -> this.hunt.surface();
        }
    }

    private void tickSurface() {
        if (this.panic == 0) {
            return;
        }
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, false);
        if (this.panic % 10 == 1) {
            this.flee();
            for (WormEntity other : this.worm.level().getEntitiesOfClass(WormEntity.class, this.worm.getBoundingBox().inflate(FELT))) {
                if (other.isLarge()) {
                    other.hunt().feel(this.worm.position());
                }
            }
        }
        if (++this.panic < RUN + this.worm.getId() % 8) {
            return;
        }
        Vec3 here = this.worm.onGround() ? this.hunt.loamHere() : null;
        if (here != null) {
            this.panic = 0;
            this.hunt.enter(here);
        } else if (this.panic > GIVE_UP) {
            this.panic = 0;
        }
    }

    private void flee() {
        Vec3 here = this.worm.position();
        float away = this.hunt.yawTo(this.fright) + 180.0F + (this.worm.getRandom().nextFloat() - 0.5F) * 60.0F;
        for (float way : WAYS) {
            Vec3 to = here.add(WormHunt.direction(away + way).scale(5.0D));
            Vec3 floor = this.hunt.stand(to);
            if (floor != null && this.worm.getNavigation().moveTo(floor.x, floor.y, floor.z, FLEE)) {
                return;
            }
        }
    }

    private Player near(double far) {
        return this.worm.level().getNearestPlayer(this.worm.getX(), this.worm.getY(), this.worm.getZ(), far,
                entity -> entity instanceof Player player && !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown());
    }
}
