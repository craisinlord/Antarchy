package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.WormEntity;
import com.craisinlord.antarchy.content.entity.worm.WormAct;
import com.craisinlord.antarchy.content.entity.worm.WormClods;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;

public class BurrowingWormRenderer extends WormRenderer {
    private final BlockRenderDispatcher blocks;

    public BurrowingWormRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(WormEntity worm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 here = worm.getPosition(partialTick);
        for (WormClods.Clod clod : worm.clods().all()) {
            pose.pushPose();
            pose.translate(clod.at.x - here.x, clod.at.y - here.y + clod.lift(partialTick), clod.at.z - here.z);
            pose.mulPose(Axis.YP.rotationDegrees(clod.yaw));
            pose.mulPose(Axis.XP.rotationDegrees(clod.tilt));
            pose.scale(clod.size, clod.size, clod.size);
            pose.translate(-0.5F, 0.0F, -0.5F);
            int lit = LevelRenderer.getLightColor(worm.level(), BlockPos.containing(clod.at.x, clod.at.y + 0.3D, clod.at.z));
            this.blocks.renderSingleBlock(clod.state, pose, buffers, lit, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        this.shadowRadius = worm.act().isAbove() ? 0.75F : 0.0F;
        if (worm.act() != WormAct.BURIED) {
            float facing = Mth.rotLerp(partialTick, worm.yBodyRotO, worm.yBodyRot);
            pose.pushPose();
            pose.translate(0.0F, worm.crawl().lift(partialTick), 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing));
            pose.mulPose(Axis.XP.rotationDegrees(-worm.crawl().pitch(partialTick)));
            pose.mulPose(Axis.YP.rotationDegrees(facing));
            super.render(worm, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    @Override
    public void renderRecursively(PoseStack pose, WormEntity worm, GeoBone bone, RenderType type, MultiBufferSource buffers, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int light, int overlay, float red, float green, float blue, float alpha) {
        float bend = switch (bone.getName()) {
            case "head" -> -worm.crawl().bend(partialTick);
            case "tail" -> worm.crawl().bend(partialTick);
            default -> 0.0F;
        } * Mth.DEG_TO_RAD;
        float before = bone.getRotZ();
        if (bend != 0.0F) {
            bone.setRotZ(before + bend);
        }
        super.renderRecursively(pose, worm, bone, type, buffers, buffer, isReRender, partialTick, light, overlay, red, green, blue, alpha);
        if (bend != 0.0F) {
            bone.setRotZ(before);
        }
    }

    @Override
    protected float getDeathMaxRotation(WormEntity worm) {
        return worm.act().isAbove() || !worm.isLarge() && worm.act() != WormAct.POP ? super.getDeathMaxRotation(worm) : 0.0F;
    }
}
