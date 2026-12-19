package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.client.model.MolewormModel;
import com.craisinlord.antarchy.content.entity.MolewormEntity;
import com.craisinlord.antarchy.content.entity.mole.MoleClods;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MolewormRenderer extends GeoEntityRenderer<MolewormEntity> {
    private static final float SHADOW = 0.25F;
    private static final float BODY_MIDDLE = 0.15F;

    private final BlockRenderDispatcher blocks;

    public MolewormRenderer(EntityRendererProvider.Context context) {
        super(context, new MolewormModel());
        this.shadowRadius = SHADOW;
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(MolewormEntity moleworm, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 here = moleworm.getPosition(partialTick);
        for (MoleClods.Clod clod : moleworm.moves().clods().all()) {
            pose.pushPose();
            pose.translate(clod.at.x - here.x, clod.at.y - here.y + clod.lift(partialTick), clod.at.z - here.z);
            pose.mulPose(Axis.YP.rotationDegrees(clod.yaw));
            pose.mulPose(Axis.XP.rotationDegrees(clod.tilt));
            pose.scale(clod.size, clod.size, clod.size);
            pose.translate(-0.5F, 0.0F, -0.5F);
            int lit = LevelRenderer.getLightColor(moleworm.level(), BlockPos.containing(clod.at.x, clod.at.y + 0.3D, clod.at.z));
            this.blocks.renderSingleBlock(clod.state, pose, buffers, lit, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        boolean under = moleworm.moves().isUnder();
        this.shadowRadius = under ? 0.0F : SHADOW;
        if (under) {
            return;
        }
        moleworm.drawAt(partialTick);
        float facing = Mth.rotLerp(partialTick, moleworm.yBodyRotO, moleworm.yBodyRot);
        pose.pushPose();
        pose.translate(0.0F, BODY_MIDDLE, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(-facing));
        pose.mulPose(Axis.XP.rotationDegrees(moleworm.moves().tumble(partialTick)));
        pose.mulPose(Axis.YP.rotationDegrees(facing));
        pose.translate(0.0F, -BODY_MIDDLE, 0.0F);
        super.render(moleworm, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
