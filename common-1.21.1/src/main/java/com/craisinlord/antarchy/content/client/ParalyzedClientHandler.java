package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.AntarchyObjects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class ParalyzedClientHandler {
    private static final int PARTICLE_INTERVAL = 3;

    private static final int PARTICLES_PER_ENTITY = 4;

    private static final double PARTICLE_RADIUS = 24.0D;

    private ParalyzedClientHandler() {
    }

    public static void clampInput(Player player, Input input) {
        if (!player.hasEffect(AntarchyObjects.PARALYZED_EFFECT.get())) {
            return;
        }

        input.left          = false;
        input.right         = false;
        input.up            = false;
        input.down          = false;
        input.leftImpulse   = 0.0F;
        input.forwardImpulse = 0.0F;
        input.jumping       = false;
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }

        LocalPlayer player = mc.player;
        if (player.hasEffect(AntarchyObjects.PARALYZED_EFFECT.get())) {
            while (mc.options.keyAttack.consumeClick()) {  }
            while (mc.options.keyUse.consumeClick())    {  }
        }
        if (player.tickCount % PARTICLE_INTERVAL != 0) {
            return;
        }

        ClientLevel level = mc.level;
        level.getEntitiesOfClass(
                LivingEntity.class,
                player.getBoundingBox().inflate(PARTICLE_RADIUS),
                entity -> entity != player
                        && entity.isAlive()
                        && entity.hasEffect(AntarchyObjects.PARALYZED_EFFECT.get())
        ).forEach(entity -> spawnStoneParticles(level, entity));
    }

    private static void spawnStoneParticles(ClientLevel level, LivingEntity entity) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockParticleOption particle = new BlockParticleOption(ParticleTypes.BLOCK, stone);

        float w = entity.getBbWidth();
        float h = entity.getBbHeight();

        for (int i = 0; i < PARTICLES_PER_ENTITY; i++) {
            double px = entity.getX() + (Math.random() - 0.5D) * w;
            double py = entity.getY() + Math.random() * h;
            double pz = entity.getZ() + (Math.random() - 0.5D) * w;

            double vx = (Math.random() - 0.5D) * 0.08D;
            double vy = Math.random() * 0.06D;
            double vz = (Math.random() - 0.5D) * 0.08D;

            level.addParticle(particle, px, py, pz, vx, vy, vz);
        }
    }
}
