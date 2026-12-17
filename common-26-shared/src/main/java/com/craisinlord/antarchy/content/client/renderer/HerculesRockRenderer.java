package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.craisinlord.anthology.boss.BossClock;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class HerculesRockRenderer extends EntityRenderer<HerculesRockEntity, HerculesRockRenderer.RockRenderState> {
    private final BlockModelResolver blockModelResolver;

    public HerculesRockRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blockModelResolver = context.getBlockModelResolver();
    }

    @Override
    public RockRenderState createRenderState() {
        return new RockRenderState();
    }

    @Override
    protected boolean affectedByCulling(HerculesRockEntity rock) {
        return false;
    }

    @Override
    public void extractRenderState(HerculesRockEntity rock, RockRenderState state, float partialTick) {
        super.extractRenderState(rock, state, partialTick);
        state.body = null;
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
        state.drawn = at.subtract(rock.getPosition(partialTick));
        state.turn = turn;
        state.light = light(rock.level(), at);
        state.body = Body.of(rock, at, this.blockModelResolver);
    }

    @Override
    public void submit(RockRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.body == null) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(state.drawn.x, state.drawn.y, state.drawn.z);
        poseStack.last().rotate(state.turn);
        state.body.submit(poseStack, collector, state.light, state.outlineColor);
        poseStack.popPose();
    }

    static int light(Level level, Vec3 at) {
        BlockPos low = BlockPos.containing(at);
        BlockPos above = BlockPos.containing(at.x, at.y + 1.6D, at.z);
        return LightCoordsUtil.pack(
                Math.max(level.getBrightness(LightLayer.BLOCK, low), level.getBrightness(LightLayer.BLOCK, above)),
                Math.max(level.getBrightness(LightLayer.SKY, low), level.getBrightness(LightLayer.SKY, above)));
    }

    record Body(float scale, List<Cell> cells) {
        static Body of(HerculesRockEntity rock, Vec3 at, BlockModelResolver resolver) {
            BlockPos above = BlockPos.containing(at.x, at.y + 1.6D, at.z);
            Map<BlockState, BlockModelRenderState> models = new HashMap<>();
            List<Vec3> spots = rock.shape().cells();
            List<Cell> cells = new ArrayList<>(spots.size());
            for (int i = 0; i < spots.size(); i++) {
                BlockState block = rock.block(i);
                if (block.getRenderShape() == RenderShape.MODEL) {
                    cells.add(new Cell(spots.get(i), models.computeIfAbsent(block, shown -> model(shown, rock.level(), above, resolver))));
                }
            }
            return new Body(rock.shape().scale(), cells);
        }

        private static BlockModelRenderState model(BlockState block, Level level, BlockPos pos, BlockModelResolver resolver) {
            BlockModelRenderState model = new BlockModelRenderState();
            resolver.update(model, block, BlockDisplayContext.create());
            List<BlockTintSource> tints = Minecraft.getInstance().getBlockColors().getTintSources(block);
            if (!tints.isEmpty() && level instanceof ClientLevel clientLevel) {
                model.tintLayers().clear();
                for (BlockTintSource tint : tints) {
                    model.tintLayers().add(tint.colorInWorld(block, clientLevel, pos));
                }
            }
            return model;
        }

        void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, int outlineColor) {
            poseStack.pushPose();
            poseStack.scale(this.scale, this.scale, this.scale);
            for (Cell cell : this.cells) {
                poseStack.pushPose();
                poseStack.translate(cell.spot.x, cell.spot.y, cell.spot.z);
                cell.model.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, outlineColor);
                poseStack.popPose();
            }
            poseStack.popPose();
        }
    }

    record Cell(Vec3 spot, BlockModelRenderState model) {
    }

    public static final class RockRenderState extends EntityRenderState {
        private Vec3 drawn = Vec3.ZERO;
        private Quaternionf turn = new Quaternionf();
        private int light;
        private Body body;
    }
}
