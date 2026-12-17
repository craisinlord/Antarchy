package com.craisinlord.antarchy.content.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;

final class CrackedBlockSubmit {
    private CrackedBlockSubmit() {
    }

    static void submit(BlockState state, int stage, PoseStack poseStack, SubmitNodeCollector collector) {
        BlockStateModel model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        collector.submitBreakingBlockModel(poseStack, model, 0L, stage);
    }
}
