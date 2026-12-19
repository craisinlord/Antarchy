package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.king.KingHead;
import com.craisinlord.antarchy.content.item.RoyalGuardianSwordItem;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public final class RoyalBladeLayer extends GeoRenderLayer<RoyalGuardianSwordItem> {
    private static final String BLADE = "blade";
    private static final double BOTTOM = -0.3D;
    private static final double TOP = 1.75D;
    private static final double SMALLER = 0.2D;
    private static final double FLARE_TICKS = 12.0D;
    private static final double RESTING = 0.3D;
    private static final double NO_FLOOR = -1000.0D;
    private static final double GLOW = 0.45D;
    private static final double GLOW_PULSE = 0.1D;
    private static final double GLOW_SPEED = 0.2D;
    private static final int FLAMES = 6;
    private static final double FLAME_WIDTH = 0.15D;
    private static final double FLAME_HEIGHT = 0.34D;
    private static final double FLAME_FLICKER = 0.08D;
    private static final double FLICKER_SPEED = 0.5D;
    private static final double FLICKER_OFFSET = 1.7D;
    private static final double SWAY = 0.03D;
    private static final double SWAY_SPEED = 0.35D;
    private static final double SWAY_OFFSET = 2.1D;
    private static final int SPIKES = 7;
    private static final double SPIKE_WIDTH = 0.06D;
    private static final double SPIKE_HEIGHT = 0.07D;
    private static final double SPIKE_HEIGHT_EXTRA = 0.03D;
    private static final float SPIKE_LEAN = 48.0F;

    private final GeoItemRenderer<RoyalGuardianSwordItem> sword;

    public RoyalBladeLayer(GeoItemRenderer<RoyalGuardianSwordItem> sword) {
        super(sword);
        this.sword = sword;
    }

    @Override
    public void render(PoseStack poseStack, RoyalGuardianSwordItem item, BakedGeoModel model, @Nullable RenderType renderType,
                       MultiBufferSource buffers, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        ItemStack stack = this.sword.getCurrentItemStack();
        if (stack == null || Minecraft.getInstance().level == null) {
            return;
        }
        RoyalGuardianSwordItem.Mode mode = RoyalGuardianSwordItem.getMode(stack);
        if (mode == RoyalGuardianSwordItem.Mode.NONE) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        double power = power(time - RoyalGuardianSwordItem.dischargeReadyAt(stack));
        KingHead head = switch (mode) {
            case FIRE -> KingHead.FIRE;
            case FROST -> KingHead.ICE;
            default -> KingHead.CROWN;
        };
        double strength = power * (GLOW + GLOW_PULSE * Math.sin(time * GLOW_SPEED));
        this.glow(poseStack, item, model, buffers, partialTick, KingLightning.glow(head, false), strength);
        switch (mode) {
            case FIRE -> flames(poseStack, buffers, time, power);
            case FROST -> spikes(poseStack, buffers, packedLight, power);
            default -> lightning(poseStack, buffers, time, power);
        }
    }

    private static double power(double sinceReady) {
        return sinceReady < 0.0D ? RESTING : 1.0D + 0.7D * Math.max(0.0D, 1.0D - sinceReady / FLARE_TICKS);
    }

    private void glow(PoseStack poseStack, RoyalGuardianSwordItem item, BakedGeoModel model, MultiBufferSource buffers,
                      float partialTick, float[] colour, double strength) {
        RenderType eyes = RenderType.eyes(this.getTextureResource(item));
        int tint = FastColor.ARGB32.color(255, channel(colour[0] * strength), channel(colour[1] * strength), channel(colour[2] * strength));
        model.getBone(BLADE).ifPresent(bone -> this.sword.renderRecursively(poseStack, item, bone, eyes, buffers,
                buffers.getBuffer(eyes), true, partialTick, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tint));
    }

    private static int channel(double value) {
        return Mth.clamp((int) (value * 255.0D), 0, 255);
    }

    private static void lightning(PoseStack poseStack, MultiBufferSource buffers, double time, double power) {
        poseStack.pushPose();
        poseStack.scale((float) SMALLER, (float) SMALLER, (float) SMALLER);
        KingLightning lightning = new KingLightning(time, NO_FLOOR);
        double bottom = BOTTOM / SMALLER;
        double top = TOP / SMALLER;
        if (power >= 1.0D || lightning.flickers(1, 0.35D)) {
            lightning.zap(new Vec3(-0.3D, bottom, 0.0D), new Vec3(0.2D, top, 0.0D), 0.11D * power, 0.7D, 0.9D, 0);
        }
        if (power >= 1.0D && lightning.flickers(2, 0.7D)) {
            lightning.zap(new Vec3(0.4D, bottom, 0.1D), new Vec3(-0.1D, top, -0.1D), 0.07D * power, 0.9D, 0.6D, 9);
        }
        lightning.draw(poseStack.last(), buffers, KingLightning.glow(KingHead.CROWN, false), (float) Math.min(1.0D, power));
        poseStack.popPose();
    }

    private static void flames(PoseStack poseStack, MultiBufferSource buffers, double time, double power) {
        RoyalSheets sheets = new RoyalSheets(poseStack.last(), buffers, LightTexture.FULL_BRIGHT);
        for (int i = 0; i < FLAMES; i++) {
            double up = BOTTOM + (TOP - BOTTOM) * i / FLAMES;
            double sway = Math.sin(time * SWAY_SPEED + i * SWAY_OFFSET) * SWAY;
            double tall = (FLAME_HEIGHT + FLAME_FLICKER * Math.sin(time * FLICKER_SPEED + i * FLICKER_OFFSET)) * power;
            sheets.flame(i & 1, sway, up, 0.0D, FLAME_WIDTH * Math.min(1.0D, power + 0.2D), tall);
        }
    }

    private static void spikes(PoseStack poseStack, MultiBufferSource buffers, int light, double power) {
        double size = Math.min(1.3D, power);
        for (int i = 0; i < SPIKES; i++) {
            int side = (i & 1) == 0 ? 1 : -1;
            poseStack.pushPose();
            poseStack.translate(side * 0.1D, BOTTOM + 0.1D + (TOP - BOTTOM - 0.3D) * i / SPIKES, 0.0D);
            poseStack.mulPose(Axis.ZP.rotationDegrees(side * -SPIKE_LEAN));
            double tall = SPIKE_HEIGHT + SPIKE_HEIGHT_EXTRA * KingLightning.random(i);
            new KingSpikes(poseStack.last(), buffers, light).put(0.0D, 0.0D, 0.0D, SPIKE_WIDTH * size, tall * size);
            poseStack.popPose();
        }
    }
}
