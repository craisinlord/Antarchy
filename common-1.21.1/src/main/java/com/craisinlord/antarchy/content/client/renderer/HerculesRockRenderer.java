package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.boss.BossClock;
import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class HerculesRockRenderer extends EntityRenderer<HerculesRockEntity> {
    public HerculesRockRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(HerculesRockEntity rock, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        if (rock.stance() == HerculesRockEntity.Stance.HELD) {
            return;
        }
        double time = BossClock.renderTime(partialTick);
        Vec3 at = rock.placeAt(time);
        Quaternionf turn = rock.turnAt(time);
        double released = rock.releaseBlend(time);
        if (released < 1.0D) {
            at = rock.heldAt().lerp(at, released);
            turn = new Quaternionf(rock.heldTurn()).slerp(turn, (float) released);
        }
        Vec3 drawn = at.subtract(rock.getPosition(partialTick));
        poseStack.pushPose();
        poseStack.translate(drawn.x, drawn.y, drawn.z);
        poseStack.mulPose(turn);
        draw(rock, at, poseStack, buffers);
        poseStack.popPose();
    }

    static void draw(HerculesRockEntity rock, Vec3 at, PoseStack poseStack, MultiBufferSource buffers) {
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        BlockPos above = BlockPos.containing(at.x, at.y + 1.6D, at.z);
        int low = LevelRenderer.getLightColor(rock.level(), BlockPos.containing(at));
        int high = LevelRenderer.getLightColor(rock.level(), above);
        int light = LightTexture.pack(Math.max(LightTexture.block(low), LightTexture.block(high)), Math.max(LightTexture.sky(low), LightTexture.sky(high)));
        float scale = rock.shape().scale();
        List<Vec3> cells = rock.shape().cells();
        poseStack.pushPose();
        poseStack.scale(scale, scale, scale);
        for (int i = 0; i < cells.size(); i++) {
            BlockState state = rock.block(i);
            if (state.getRenderShape() != RenderShape.MODEL) {
                continue;
            }
            Vec3 cell = cells.get(i);
            int tint = Minecraft.getInstance().getBlockColors().getColor(state, rock.level(), above, 0);
            VertexConsumer buffer = buffers.getBuffer(ItemBlockRenderTypes.getRenderType(state, false));
            poseStack.pushPose();
            poseStack.translate(cell.x, cell.y, cell.z);
            blocks.getModelRenderer().renderModel(poseStack.last(), buffer, state, blocks.getBlockModel(state),
                    (tint >> 16 & 255) / 255.0F, (tint >> 8 & 255) / 255.0F, (tint & 255) / 255.0F, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(HerculesRockEntity rock) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
