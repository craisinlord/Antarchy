package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.client.hive.HiveDancer;
import com.craisinlord.antarchy.content.entity.swarm.AntSwarmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;

public class AntWaveRenderer extends EntityRenderer<AntSwarmEntity, AntWaveRenderer.WaveRenderState> {
    private static final Identifier ANT = Antarchy.id("ant");
    private static final Identifier TERMITE = Antarchy.id("termite");
    private static final Identifier[] TEXTURES = {
            Antarchy.id("textures/entity/brown_ant.png"),
            Antarchy.id("textures/entity/red_ant.png"),
            Antarchy.id("textures/entity/termite.png"),
            Antarchy.id("textures/entity/rainbow_ant.png")
    };
    private static final int TERMITES = 2;
    private static final double FAR = 32.0D;
    private static final double STRIDE_TICKS = 5.0D;

    private final Map<AntSwarmEntity, AntWaveCrowd> crowds = new WeakHashMap<>();

    public AntWaveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public WaveRenderState createRenderState() {
        return new WaveRenderState();
    }

    @Override
    protected boolean affectedByCulling(AntSwarmEntity swarm) {
        return false;
    }

    @Override
    public void extractRenderState(AntSwarmEntity swarm, WaveRenderState state, float partialTick) {
        super.extractRenderState(swarm, state, partialTick);
        state.ants = List.of();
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
        List<Ant> ants = new ArrayList<>();
        for (AntWaveCrowd.Runner runner : crowd.runners()) {
            Matrix4f at = new Matrix4f()
                    .translate(dx + runner.x(partialTick), dy + runner.y(partialTick), dz + runner.z(partialTick))
                    .rotateY((180.0F - crowd.heading(partialTick) + runner.sway) * Mth.DEG_TO_RAD)
                    .rotateZ(runner.lean(partialTick))
                    .rotateX(runner.pitch(partialTick))
                    .scale(runner.size * Math.min(1.0F, risen * 1.6F));
            ants.add(new Ant(runner.kind, at, (crowd.ticks(partialTick) + runner.offset) / STRIDE_TICKS));
        }
        state.ants = ants;
    }

    @Override
    public void submit(WaveRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.ants.isEmpty()) {
            return;
        }
        List<Ant> ants = state.ants;
        int light = state.lightCoords;
        boolean far = state.distanceToCameraSq > FAR * FAR;
        for (int i = 0; i < TEXTURES.length; i++) {
            int kind = i;
            Identifier model = kind == TERMITES ? TERMITE : ANT;
            HiveDancer dancer = HiveDancer.of(model, model);
            if (dancer == null) {
                continue;
            }
            HiveDancer.Clip walk = dancer.loop("walk");
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURES[kind]), (pose, out) -> {
                for (Ant ant : ants) {
                    if (ant.kind == kind) {
                        dancer.draw(out, new Matrix4f(pose.pose()).mul(ant.at), new HiveDancer.Pose(walk, null, 1.0F, ant.stride), far, light);
                    }
                }
            });
        }
    }

    public static final class WaveRenderState extends EntityRenderState {
        private List<Ant> ants = List.of();
    }

    private record Ant(int kind, Matrix4f at, double stride) {
    }
}
