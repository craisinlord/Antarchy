package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.anthology.boss.BossClock;
import com.craisinlord.antarchy.content.entity.kraken.KrakenConduit;
import com.craisinlord.antarchy.content.entity.kraken.KrakenEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class KrakenConduitRenderer extends EntityRenderer<KrakenConduit> {
    private static final float SIZE = 2.6F;
    private static final double KRAKEN_MIDDLE = 31.0D;
    private static final double BEAM_STARTS_ABOVE = 2.0D;
    private static final double RED_TICKS = 5.0D;
    private static final double SHAKE_TICKS = 6.0D;
    private static final float SHAKE = 0.14F;
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Vector3f CAGE_AXIS = new Vector3f(0.5F, 1.0F, 0.5F).normalize();

    private final ModelPart eye;
    private final ModelPart wind;
    private final ModelPart shell;
    private final ModelPart cage;

    public KrakenConduitRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.eye = context.bakeLayer(ModelLayers.CONDUIT_EYE);
        this.wind = context.bakeLayer(ModelLayers.CONDUIT_WIND);
        this.shell = context.bakeLayer(ModelLayers.CONDUIT_SHELL);
        this.cage = context.bakeLayer(ModelLayers.CONDUIT_CAGE);
    }

    @Override
    public void render(KrakenConduit conduit, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        double time = BossClock.renderTime(partialTick);
        boolean awake = conduit.awake(time);
        double since = conduit.sinceStruck(time);
        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(since < RED_TICKS));
        float bob = (float) Math.sin(time * 0.1D) * 0.18F;
        Vec3 lag = conduit.at(time).subtract(conduit.getPosition(partialTick));
        poseStack.pushPose();
        poseStack.translate(lag.x, lag.y + bob, lag.z);
        if (awake) {
            this.beam(conduit, time, bob, partialTick, poseStack, buffers, light);
        }
        if (since < SHAKE_TICKS) {
            float shake = SHAKE * (float) (1.0D - since / SHAKE_TICKS);
            poseStack.translate(Math.sin(since * 5.0D) * shake, 0.0D, Math.cos(since * 4.0D) * shake);
        }
        poseStack.scale(SIZE, SIZE, SIZE);
        if (awake) {
            this.open(conduit, time, poseStack, buffers, overlay);
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees((float) (time * 6.0D % 360.0D)));
            this.shell.render(poseStack, ConduitRenderer.SHELL_TEXTURE.buffer(buffers, RenderType::entitySolid), light, overlay);
        }
        poseStack.popPose();
        super.render(conduit, yaw, partialTick, poseStack, buffers, light);
    }

    private void open(KrakenConduit conduit, double time, PoseStack poseStack, MultiBufferSource buffers, int overlay) {
        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationAxis((float) (time * 0.0375D % Mth.TWO_PI), CAGE_AXIS));
        this.cage.render(poseStack, ConduitRenderer.ACTIVE_SHELL_TEXTURE.buffer(buffers, RenderType::entityCutoutNoCull), FULL_BRIGHT, overlay);
        if (conduit.struck() > 0) {
            int crack = Math.min(9, conduit.struck() * 10 / KrakenConduit.HITS);
            VertexConsumer cracks = new SheetedDecalTextureGenerator(buffers.getBuffer(ModelBakery.DESTROY_TYPES.get(crack)), poseStack.last().pose(), poseStack.last().normal(), 1.0F);
            this.cage.render(poseStack, cracks, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
        poseStack.popPose();

        int side = (int) (time / 66.0D) % 3;
        poseStack.pushPose();
        if (side == 1) {
            poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        } else if (side == 2) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
        VertexConsumer wind = (side == 1 ? ConduitRenderer.VERTICAL_WIND_TEXTURE : ConduitRenderer.WIND_TEXTURE).buffer(buffers, RenderType::entityCutoutNoCull);
        this.wind.render(poseStack, wind, FULL_BRIGHT, overlay);
        poseStack.popPose();
        poseStack.pushPose();
        poseStack.scale(0.875F, 0.875F, 0.875F);
        poseStack.mulPose(new Quaternionf().rotationXYZ(Mth.PI, 0.0F, Mth.PI));
        this.wind.render(poseStack, wind, FULL_BRIGHT, overlay);
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.scale(2.0F / 3.0F, 2.0F / 3.0F, 2.0F / 3.0F);
        poseStack.mulPose(new Quaternionf().rotationYXZ(-this.entityRenderDispatcher.camera.getYRot() * Mth.DEG_TO_RAD, this.entityRenderDispatcher.camera.getXRot() * Mth.DEG_TO_RAD, Mth.PI));
        this.eye.render(poseStack, ConduitRenderer.OPEN_EYE_TEXTURE.buffer(buffers, RenderType::entityCutoutNoCull), FULL_BRIGHT, overlay);
        poseStack.popPose();
    }

    private void beam(KrakenConduit conduit, double time, float bob, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        KrakenEntity kraken = conduit.owner();
        if (kraken == null || kraken.shield(time) <= 0.0F) {
            return;
        }
        Vec3 from = conduit.at(time).add(0.0D, bob, 0.0D);
        Vec3 to = kraken.getPosition(partialTick).add(0.0D, KRAKEN_MIDDLE, 0.0D).subtract(from);
        poseStack.pushPose();
        poseStack.translate(0.0D, -BEAM_STARTS_ABOVE, 0.0D);
        int ticks = (int) Math.floor(time);
        EnderDragonRenderer.renderCrystalBeams((float) to.x, (float) to.y, (float) to.z, (float) (time - ticks), ticks, poseStack, buffers, light);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(KrakenConduit conduit) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
