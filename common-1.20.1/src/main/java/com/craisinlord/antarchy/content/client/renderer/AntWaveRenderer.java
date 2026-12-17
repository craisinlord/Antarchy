package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.hive.HiveDancer;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

public class AntWaveRenderer extends EntityRenderer<AntSwarmEntity> {
    private static final ResourceLocation ANT = Antarchy.id("geo/ant.geo.json");
    private static final ResourceLocation ANT_MOVES = Antarchy.id("animations/ant.animation.json");
    private static final ResourceLocation TERMITE = Antarchy.id("geo/termite.geo.json");
    private static final ResourceLocation TERMITE_MOVES = Antarchy.id("animations/termite.animation.json");
    private static final ResourceLocation[] TEXTURES = {
            Antarchy.id("textures/entity/brown_ant.png"),
            Antarchy.id("textures/entity/red_ant.png"),
            Antarchy.id("textures/entity/termite.png"),
            Antarchy.id("textures/entity/rainbow_ant.png")
    };
    private static final int TERMITES = 2;
    private static final double SPREAD = 7.0D;
    private static final double FAR = 32.0D;
    private static final double STRIDE_TICKS = 5.0D;

    private final Map<AntSwarmEntity, AntWaveCrowd> crowds = new WeakHashMap<>();

    public AntWaveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(AntSwarmEntity swarm, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(swarm.getBoundingBox().inflate(SPREAD));
    }

    @Override
    public void render(AntSwarmEntity swarm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Entity rider = swarm.owner();
        if (rider == null) {
            return;
        }
        AntWaveCrowd crowd = this.crowds.computeIfAbsent(swarm, key -> new AntWaveCrowd());
        crowd.catchUp(swarm, rider);
        float risen = crowd.risen(partialTick);
        if (risen <= 0.0F) {
            return;
        }
        float dx = (float) (Mth.lerp(partialTick, rider.xOld, rider.getX()) - Mth.lerp(partialTick, swarm.xOld, swarm.getX()));
        float dy = (float) (Mth.lerp(partialTick, rider.yOld, rider.getY()) - Mth.lerp(partialTick, swarm.yOld, swarm.getY()));
        float dz = (float) (Mth.lerp(partialTick, rider.zOld, rider.getZ()) - Mth.lerp(partialTick, swarm.zOld, swarm.getZ()));
        Matrix4f origin = new Matrix4f(pose.last().pose()).translate(dx, dy, dz);
        int lit = this.entityRenderDispatcher.getPackedLightCoords(rider, partialTick);
        boolean far = this.entityRenderDispatcher.distanceToSqr(rider) > FAR * FAR;
        for (int kind = 0; kind < TEXTURES.length; kind++) {
            HiveDancer dancer = kind == TERMITES ? HiveDancer.of(TERMITE, TERMITE_MOVES) : HiveDancer.of(ANT, ANT_MOVES);
            if (dancer == null) {
                continue;
            }
            HiveDancer.Clip walk = dancer.loop("walk");
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES[kind]));
            for (AntWaveCrowd.Runner runner : crowd.runners()) {
                if (runner.kind != kind) {
                    continue;
                }
                Matrix4f at = new Matrix4f(origin)
                        .translate(runner.x(partialTick), runner.y(partialTick), runner.z(partialTick))
                        .rotateY((180.0F - crowd.heading(partialTick) + runner.sway) * Mth.DEG_TO_RAD)
                        .rotateZ(runner.lean(partialTick))
                        .rotateX(runner.pitch(partialTick))
                        .scale(runner.size * Math.min(1.0F, risen * 1.6F));
                double stride = (crowd.ticks(partialTick) + runner.offset) / STRIDE_TICKS;
                dancer.draw(out, at, new HiveDancer.Pose(walk, null, 1.0F, stride), far, lit);
            }
        }
    }

    @Override
    public ResourceLocation getTextureLocation(AntSwarmEntity swarm) {
        return TEXTURES[0];
    }
}
