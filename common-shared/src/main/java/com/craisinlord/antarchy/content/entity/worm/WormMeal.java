package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.entity.WormEntity;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class WormMeal {
    private static final double SMELL = 10.0D;
    private static final double REACH = 1.1D;
    private static final double COME_UP = 1.8D;
    private static final double DIG_SPEED = 0.2D;
    private static final int ENOUGH = 3;
    private static final int CHEW = 10;
    private static final int GROWING = 22;
    private static final int PATIENCE = 200;

    private final WormHunt hunt;
    private final WormEntity worm;
    @Nullable
    private ItemEntity food;
    private int eaten;
    private int chewed;
    private int tried;
    private int skip;

    WormMeal(WormHunt hunt, WormEntity worm) {
        this.hunt = hunt;
        this.worm = worm;
    }

    public int eaten() {
        return this.eaten;
    }

    public void setEaten(int eaten) {
        this.eaten = eaten;
    }

    public boolean isBusy() {
        return this.food != null || this.eaten >= ENOUGH;
    }

    boolean tick(boolean distracted) {
        WormAct act = this.worm.act();
        if (this.worm.isLarge() || act != WormAct.SURFACE && act != WormAct.BURIED) {
            return false;
        }
        if (this.skip > 0) {
            this.skip--;
        }
        if (this.eaten >= ENOUGH) {
            return act == WormAct.BURIED ? this.grow() : !distracted && this.hide();
        }
        if (distracted || this.worm.getGrowthStage() == WormEntity.GrowthStage.SMALL && act == WormAct.BURIED) {
            this.food = null;
            return false;
        }
        if (this.food == null && this.skip <= 0 && this.worm.tickCount % 20 == 0) {
            this.food = this.smell();
            this.tried = 0;
            this.chewed = 0;
        }
        if (this.food == null) {
            return false;
        }
        if (!this.food.isAlive() || ++this.tried > PATIENCE) {
            this.skip = this.food.isAlive() ? PATIENCE : 0;
            this.food = null;
            return false;
        }
        if (act == WormAct.BURIED) {
            this.comeUp();
        } else {
            this.eat();
        }
        return true;
    }

    private void comeUp() {
        Vec3 at = this.food.position();
        if (this.hunt.flatDistance(at) > COME_UP && this.hunt.dig(at, DIG_SPEED)) {
            return;
        }
        this.worm.face(this.hunt.yawTo(at));
        this.worm.setAct(WormAct.RISE);
    }

    private void eat() {
        Vec3 at = this.food.position();
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, false);
        if (this.hunt.flatDistance(at) > REACH || Math.abs(at.y - this.worm.getY()) > 1.5D) {
            this.hunt.crawlTo(at, 1.0D);
            return;
        }
        this.worm.getNavigation().stop();
        if (++this.chewed < CHEW) {
            return;
        }
        this.chewed = 0;
        this.tried = 0;
        ItemStack left = this.food.getItem().copy();
        left.shrink(1);
        if (left.isEmpty()) {
            this.food.discard();
            this.food = this.smell();
        } else {
            this.food.setItem(left);
        }
        this.worm.munch();
        this.worm.heal(4.0F);
        if (++this.eaten >= ENOUGH) {
            this.food = null;
        }
    }

    private boolean hide() {
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, false);
        if (!this.worm.onGround()) {
            return true;
        }
        Vec3 here = this.hunt.loamHere();
        if (here != null) {
            this.hunt.enter(here);
            return true;
        }
        if (this.hunt.goHome()) {
            return true;
        }
        this.worm.goalSelector().setControlFlag(Goal.Flag.MOVE, true);
        return false;
    }

    private boolean grow() {
        if (this.worm.actTicks() < GROWING) {
            return true;
        }
        this.eaten = 0;
        boolean big = this.worm.getGrowthStage() == WormEntity.GrowthStage.MEDIUM;
        this.worm.setGrowthStage(big ? WormEntity.GrowthStage.LARGE : WormEntity.GrowthStage.MEDIUM);
        this.worm.setHealth(this.worm.getMaxHealth());
        if (big) {
            this.hunt.emerge();
        }
        return true;
    }

    @Nullable
    private ItemEntity smell() {
        if (!this.worm.mayTakeItems()) {
            return null;
        }
        List<ItemEntity> found = this.worm.level().getEntitiesOfClass(ItemEntity.class, this.worm.getBoundingBox().inflate(SMELL, 3.0D, SMELL),
                item -> item.isAlive() && item.onGround() && this.worm.isFood(item.getItem()));
        ItemEntity best = null;
        for (ItemEntity item : found) {
            if (best == null || item.distanceToSqr(this.worm) < best.distanceToSqr(this.worm)) {
                best = item;
            }
        }
        return best;
    }
}
