package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.entity.SpitBugProjectileEntity;
import com.craisinlord.antarchy.content.entity.bug.Goo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;

public class SpitBugProjectileRenderer extends EntityRenderer<SpitBugProjectileEntity, SpitBugProjectileRenderer.SpitBugProjectileRenderState> {
    private static final Identifier GLOB = Antarchy.id("textures/entity/spit_bug_goo/glob.png");
    private static final Identifier[] PUDDLES = {
            Antarchy.id("textures/entity/spit_bug_goo/puddle_1.png"),
            Antarchy.id("textures/entity/spit_bug_goo/puddle_2.png"),
            Antarchy.id("textures/entity/spit_bug_goo/puddle_3.png")
    };
    private static final float GLOB_SIZE = 0.6F;
    private static final float LIFT = 0.02F;

    public SpitBugProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public SpitBugProjectileRenderState createRenderState() {
        return new SpitBugProjectileRenderState();
    }

    @Override
    protected AABB getBoundingBoxForCulling(SpitBugProjectileEntity entity, float partialTick) {
        AABB box = super.getBoundingBoxForCulling(entity, partialTick);
        return entity.isLingering() ? box.inflate(Goo.CELLS / 2.0D, 1.0D, Goo.CELLS / 2.0D) : box;
    }

    @Override
    public void extractRenderState(SpitBugProjectileEntity entity, SpitBugProjectileRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.lingering = entity.isLingering();
        state.lie = entity.lie();
        state.spread = entity.spread(partialTick);
        state.spin = (entity.tickCount + partialTick) * 12.0F;
        state.id = entity.getId();
    }

    @Override
    public void submit(SpitBugProjectileRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        int light = state.lightCoords;
        poseStack.pushPose();
        if (state.lingering) {
            float[] lie = state.lie;
            float spread = state.spread;
            float lift = LIFT + (state.id & 7) * 0.002F;
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PUDDLES[Math.floorMod(state.id, PUDDLES.length)]),
                    (pose, out) -> puddle(pose, out, lie, spread, lift, light));
        } else {
            poseStack.translate(0.0F, 0.25F, 0.0F);
            poseStack.rotate(Axis.YP.rotationDegrees(state.spin));
            poseStack.rotate(Axis.XP.rotationDegrees(state.spin * 0.7F));
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(GLOB), (pose, out) -> glob(pose, out, GLOB_SIZE * 0.5F, light));
        }
        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }

    private static void puddle(PoseStack.Pose pose, VertexConsumer out, float[] lie, float spread, float lift, int light) {
        if (lie == null) {
            return;
        }
        float half = Goo.CELLS * 0.5F;
        for (int i = 0; i < lie.length; i++) {
            float x = i % Goo.CELLS - half;
            float z = i / Goo.CELLS - half;
            if (Float.isNaN(lie[i]) || Math.max(Math.abs(x + 0.5F), Math.abs(z + 0.5F)) > half * spread) {
                continue;
            }
            float y = lie[i] + lift;
            float u = (x + half) / Goo.CELLS;
            float v = (z + half) / Goo.CELLS;
            float size = 1.0F / Goo.CELLS;
            vertex(out, pose, x, y, z, u, v, light, Direction.UP);
            vertex(out, pose, x, y, z + 1.0F, u, v + size, light, Direction.UP);
            vertex(out, pose, x + 1.0F, y, z + 1.0F, u + size, v + size, light, Direction.UP);
            vertex(out, pose, x + 1.0F, y, z, u + size, v, light, Direction.UP);
        }
    }

    private static void glob(PoseStack.Pose pose, VertexConsumer out, float r, int light) {
        for (Direction side : Direction.values()) {
            float nx = side.getStepX();
            float ny = side.getStepY();
            float nz = side.getStepZ();
            float ax = ny != 0.0F ? 1.0F : nz;
            float az = ny != 0.0F ? 0.0F : -nx;
            float by = ny != 0.0F ? 0.0F : 1.0F;
            float bz = ny;
            for (int corner = 0; corner < 4; corner++) {
                float a = corner == 0 || corner == 3 ? -1.0F : 1.0F;
                float b = corner < 2 ? -1.0F : 1.0F;
                vertex(out, pose, (nx + ax * a) * r, (ny + by * b) * r, (nz + az * a + bz * b) * r, (a + 1.0F) * 0.5F, (b + 1.0F) * 0.5F, light, side);
            }
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float u, float v, int light, Direction normal) {
        out.addVertex(pose, x, y, z)
                .setColor(1.0F, 1.0F, 1.0F, 1.0F)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, normal.getStepX(), normal.getStepY(), normal.getStepZ());
    }

    public static class SpitBugProjectileRenderState extends EntityRenderState {
        public boolean lingering;
        public float[] lie;
        public float spread;
        public float spin;
        public int id;
    }
}
