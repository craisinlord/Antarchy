package com.craisinlord.antarchy.content.worldgen.thoraxis;

import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.antarchy.content.effect.CommandedEntityAccess;
import com.craisinlord.antarchy.content.entity.ManticoreEntity;
import com.craisinlord.antarchy.content.entity.royal.QueenEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class QueenCageGuests {
    private static final double GAP = 1.0D;
    private static final double PUFF_DISTANCE = 3.0D;
    private static final double BOUNCE = 0.15D;

    private QueenCageGuests() {
    }

    static boolean unwelcome(Entity entity) {
        if (!(entity instanceof Mob mob) || entity instanceof QueenEntity || entity.isPassenger()
                || entity instanceof ManticoreEntity manticore && (manticore.isQueenSummoned() || manticore.isPlayerSummoned())
                || entity instanceof OwnableEntity owned && owned.getOwner() instanceof Player
                || entity instanceof CommandedEntityAccess commanded && commanded.antarchy$getCommanderUuid() != null) {
            return false;
        }
        return !(mob.getLeashHolder() instanceof Player) && !mob.hasPassenger(rider -> rider instanceof Player);
    }

    static void turnAway(ServerLevel level, QueenCageLayout cage, Mob mob) {
        Vec3 from = mob.position();
        double gap = GAP + mob.getBbWidth() * 0.5D;
        double height = QueenCageLayout.height(from.y);
        if (!QueenCageLayout.insideShape(from.x - cage.centerX(), height, from.z - cage.centerZ(), gap)) {
            return;
        }
        Vec3 to = cage.pushedOut(from, gap);
        Vec3 out = cage.inward(from.x, from.z).scale(-1.0D);
        double lift = QueenCageLayout.CAGE_HEIGHT + gap - height;
        if (lift < to.distanceTo(from)) {
            double side = from.y < 0.0D ? -1.0D : 1.0D;
            to = from.add(0.0D, lift * side, 0.0D);
            out = new Vec3(0.0D, side, 0.0D);
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
        boolean far = from.distanceTo(to) > PUFF_DISTANCE;
        if (far) {
            puff(level, mob);
        }
        mob.setPos(to.x, to.y, to.z);
        Vec3 velocity = GravityApi.getWorldVelocity(mob);
        double along = velocity.dot(out);
        if (along < BOUNCE) {
            GravityApi.setWorldVelocity(mob, velocity.add(out.scale(BOUNCE - along)));
        }
        if (far) {
            puff(level, mob);
        }
    }

    private static void puff(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5D, mob.getZ(), 16,
                mob.getBbWidth() * 0.4D, mob.getBbHeight() * 0.3D, mob.getBbWidth() * 0.4D, 0.04D);
    }
}
