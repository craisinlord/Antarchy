package com.craisinlord.antarchy.content.entity.cavaryn;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public interface PackBug {
    BugMove move();

    void setMove(BugMove move);

    boolean bite(LivingEntity target);

    BugBody body();

    boolean servesPlayer();

    default void letClimb(boolean climb) {
    }

    default void bowledOver() {
        if (this instanceof Mob bug && bug.isAggressive()) {
            this.setMove(BugMove.CRASH);
        }
    }

    default Vec3 toLocal(Vec3 world) {
        return world;
    }

    default Vec3 toWorld(Vec3 local) {
        return local;
    }
}
