package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.emperor.VenomGlobEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class VenomGlobRenderer extends EntityRenderer<VenomGlobEntity> {
    private static final int PUFFS = 12;
    private static final int FRAMES = 4;
    private static final double SHUFFLE_TICKS = 2.0D;
    private static final float SPREAD = 0.6F;
    private static final float SIZE = 0.25F;
    private static final ResourceLocation[] SPRITES = new ResourceLocation[FRAMES];

    static {
        for (int i = 0; i < FRAMES; i++) {
            SPRITES[i] = ResourceLocation.withDefaultNamespace("textures/particle/effect_" + (i + 3) + ".png");
        }
    }

    public VenomGlobRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(VenomGlobEntity glob, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        double time = BossClock.renderTime(partialTick);
        Vec3 at = glob.placeAt(time);
        if (at == null) {
            return;
        }
        Vec3 drawn = at.subtract(glob.getPosition(partialTick));
        RandomSource random = RandomSource.create(glob.getId() * 31L + Mth.lfloor(time / SHUFFLE_TICKS));
        for (int i = 0; i < PUFFS; i++) {
            poseStack.pushPose();
            poseStack.translate(drawn.x + (random.nextFloat() - 0.5F) * SPREAD, drawn.y + (random.nextFloat() - 0.5F) * SPREAD,
                    drawn.z + (random.nextFloat() - 0.5F) * SPREAD);
            poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(SPRITES[random.nextInt(FRAMES)]));
            corner(buffer, poseStack.last(), -SIZE, -SIZE, 0.0F, 1.0F, glob.color());
            corner(buffer, poseStack.last(), SIZE, -SIZE, 1.0F, 1.0F, glob.color());
            corner(buffer, poseStack.last(), SIZE, SIZE, 1.0F, 0.0F, glob.color());
            corner(buffer, poseStack.last(), -SIZE, SIZE, 0.0F, 0.0F, glob.color());
            poseStack.popPose();
        }
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v, int color) {
        buffer.addVertex(pose, x, y, 0.0F).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(VenomGlobEntity glob) {
        return SPRITES[0];
    }
}
