package com.craisinlord.antarchy.content.entity.royal;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity.FrozenBolt;
import com.craisinlord.antarchy.content.entity.royal.beam.RoyalBeamElement;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class QueenFrozenVolley {
    private final QueenEntity queen;
    private final List<FrozenBolt> frozenVolleyBolts = new ArrayList<>();

    QueenFrozenVolley(QueenEntity queen) {
        this.queen = queen;
    }

    void tickFrozenVolley() {
        if (this.frozenVolleyBolts.isEmpty()) {
            return;
        }
        this.frozenVolleyBolts.removeIf(bolt -> !bolt.projectile().isAlive());
        boolean release = false;
        if (this.queen.frozenVolleyReleaseTicks > 0) {
            release = --this.queen.frozenVolleyReleaseTicks <= 0;
        } else if (!this.queen.royalEffects.active("momentum_lock")) {
            release = true;
        }
        if (!release) {
            for (FrozenBolt bolt : this.frozenVolleyBolts) {
                bolt.projectile().setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        for (FrozenBolt bolt : this.frozenVolleyBolts) {
            RoyalElementalProjectileEntity projectile = bolt.projectile();
            projectile.setNoGravity(false);
            projectile.setDeltaMovement(bolt.velocity());
            projectile.tickCount = 0;
            projectile.needsSync = true;
            projectile.syncVelocity = true;
        }
        this.frozenVolleyBolts.clear();
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), 0.7F);
    }

    void discardFrozenVolley() {
        for (FrozenBolt bolt : this.frozenVolleyBolts) {
            bolt.projectile().discard();
        }
        this.frozenVolleyBolts.clear();
        this.queen.frozenVolleyReleaseTicks = 0;
    }

    void fireFrozenVolleyBolt(ServerLevel level, RoyalHead head) {
        LivingEntity target = null;
        LivingEntity assigned = head.target(level);
        if (assigned != null && assigned.isAlive() && this.queen.frozenPositions.containsKey(assigned.getUUID())) {
            target = assigned;
        } else {
            LivingEntity primary = this.queen.getTarget();
            if (primary != null && primary.isAlive() && this.queen.frozenPositions.containsKey(primary.getUUID())) {
                target = primary;
            }
        }
        if (target == null) {
            return;
        }
        Vec3 origin = this.queen.headAnchor(head);
        Vec3 direction = target.getEyePosition().subtract(origin).normalize();
        RoyalElementalProjectileEntity projectile = RoyalElementalProjectileEntity.create(
                level, this.queen, RoyalBeamElement.DREAM_FIRE, origin, direction);
        Vec3 velocity = projectile.getDeltaMovement();
        projectile.setNoGravity(true);
        projectile.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(projectile);
        this.frozenVolleyBolts.add(new FrozenBolt(projectile, velocity));
        this.queen.triggerAnim(head.slot().controllerName(), "shoot");
        this.queen.playRoyalSound(AntarchySoundEvents.QUEEN_BEAM_SHOOT.get(), 1.2F);
    }
}
