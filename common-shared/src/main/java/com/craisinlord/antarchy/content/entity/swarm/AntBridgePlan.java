package com.craisinlord.antarchy.content.entity.swarm;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

record AntBridgePlan(Vec3 start, Vec3 end) {
    private static final double EDGE_SEARCH = 3.0D;
    private static final double STEP = 0.25D;
    private static final double DROP = 1.5D;
    private static final float LEVEL_PITCH = 40.0F;

    static Optional<AntBridgePlan> across(Player wearer, double longest) {
        if (!wearer.onGround() || Math.abs(wearer.getXRot()) > LEVEL_PITCH) {
            return Optional.empty();
        }
        Level level = wearer.level();
        Vec3 feet = wearer.position();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, wearer.getYRot());
        double edge = -1.0D;
        for (double along = STEP; along <= EDGE_SEARCH; along += STEP) {
            if (!ground(level, feet.add(ahead.scale(along)))) {
                edge = along;
                break;
            }
        }
        if (edge < 0.0D) {
            return Optional.empty();
        }
        for (double along = edge; along <= edge + longest; along += STEP) {
            Vec3 at = feet.add(ahead.scale(along));
            if (blocked(level, at)) {
                return Optional.empty();
            }
            if (ground(level, at)) {
                return Optional.of(new AntBridgePlan(feet.add(ahead.scale(edge - 0.5D)), feet.add(ahead.scale(along + 0.5D))));
            }
        }
        return Optional.empty();
    }

    double length() {
        return this.start.distanceTo(this.end);
    }

    private static boolean ground(Level level, Vec3 at) {
        return AntFooting.supported(level, at.x, at.y, at.z, DROP);
    }

    private static boolean blocked(Level level, Vec3 at) {
        BlockPos body = BlockPos.containing(at.x, at.y + 0.5D, at.z);
        return !level.getBlockState(body).getCollisionShape(level, body).isEmpty();
    }
}
