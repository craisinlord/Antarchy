package com.craisinlord.antarchy.content.entity.jerry;

import com.craisinlord.antarchy.content.entity.JerryEntity;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

public final class EatNucleusGoal extends Goal {
    private static final double SMELLS = 10.0D;
    private static final int LOOKS_EVERY = 10;
    private static final int FRESH_TICKS = 20;
    private static final int GIVES_UP = 160;
    private static final int SULKS = 200;
    private static final double FLIES = 0.3D;
    private static final double CLOSE = 2.0D;

    private final JerryEntity jerry;
    private ItemEntity food;
    private int ticks;
    private int sulksUntil;

    public EatNucleusGoal(JerryEntity jerry) {
        this.jerry = jerry;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (this.jerry.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || this.jerry.tickCount < this.sulksUntil || !this.hungry()) {
            return false;
        }
        this.food = this.jerry.level().getEntitiesOfClass(ItemEntity.class, this.jerry.getBoundingBox().inflate(SMELLS), EatNucleusGoal::edible).stream()
                .min(Comparator.comparingDouble(this.jerry::distanceToSqr)).orElse(null);
        return this.food != null;
    }

    @Override
    public boolean canContinueToUse() {
        return this.hungry() && this.food != null && edible(this.food) && this.ticks < GIVES_UP;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticks = 0;
    }

    @Override
    public void stop() {
        if (this.ticks >= GIVES_UP) {
            this.sulksUntil = this.jerry.tickCount + SULKS;
        }
        this.food = null;
        this.jerry.getNavigation().stop();
    }

    @Override
    public void tick() {
        Vec3 spot = this.food.position();
        this.jerry.getLookControl().setLookAt(this.food, 30.0F, 30.0F);
        if (this.food.getAge() >= FRESH_TICKS && this.jerry.getBoundingBox().inflate(0.3D).intersects(this.food.getBoundingBox())) {
            this.jerry.swallow(this.food);
            return;
        }
        if (this.jerry.isAdultStage()) {
            Vec3 way = this.jerry.toLocal(spot.subtract(this.jerry.position())).add(0.0D, 0.05D, 0.0D);
            double distance = way.length();
            double speed = Math.min(FLIES, distance * 0.2D + 0.03D);
            this.jerry.face(spot);
            this.jerry.setDeltaMovement(this.jerry.getDeltaMovement().lerp(distance < 0.01D ? Vec3.ZERO : way.scale(speed / distance), 0.25D));
        } else if (this.jerry.distanceToSqr(spot) < CLOSE * CLOSE) {
            this.jerry.getNavigation().stop();
            this.jerry.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0D);
        } else if (this.ticks % 8 == 0) {
            this.jerry.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D);
        }
        this.ticks++;
    }

    private boolean hungry() {
        return this.jerry.getStage() != JerryEntity.Stage.GAMMA && this.jerry.move() == JerryMove.NONE && this.jerry.host() == null && !this.jerry.isPassenger();
    }

    private static boolean edible(ItemEntity item) {
        return item.isAlive() && item.onGround() && JerryEntity.isNucleus(item.getItem());
    }
}
