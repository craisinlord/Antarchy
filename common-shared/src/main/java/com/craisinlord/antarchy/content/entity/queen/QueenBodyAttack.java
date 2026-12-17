package com.craisinlord.antarchy.content.entity.queen;

import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

abstract class QueenBodyAttack extends QueenAttack {
    QueenBodyAttack(QueenFight fight, @Nullable LivingEntity target) {
        super(fight, target);
    }

    @Override
    Set<QueenTrack> tracks() {
        return tracks(QueenTrack.BODY);
    }

    @Override
    protected void stop() {
        this.boss.endMove(QueenTrack.BODY);
        this.boss.stopPath();
        this.boss.setFlying(false);
        this.boss.setStriding(false);
    }
}
