package com.craisinlord.antarchy.content.entity.brutalfly;

import com.craisinlord.antarchy.content.entity.EntityMotionSync;
import com.craisinlord.anthology.gravity.GravityApi;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

final class BrutalflyCarry {
    private static final double FASTEST = 1.6D;

    private BrutalflyCarry() {
    }

    static void pull(Entity entity, Vec3 to) {
        Vec3 step = to.subtract(entity.position());
        double length = step.length();
        if (length > FASTEST) {
            step = step.scale(FASTEST / length);
        }
        move(entity, step);
        entity.fallDistance = 0.0F;
    }

    static void fling(Entity entity, Vec3 velocity) {
        move(entity, velocity);
        entity.fallDistance = 0.0F;
    }

    private static void move(Entity entity, Vec3 velocity) {
        GravityApi.setWorldVelocity(entity, velocity);
        entity.setOnGround(false);
        entity.needsSync = true;
        EntityMotionSync.mark(entity);
        if (entity instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
        }
    }
}
