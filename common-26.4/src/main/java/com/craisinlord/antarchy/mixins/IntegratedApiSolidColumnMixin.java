package com.craisinlord.antarchy.mixins;

import com.craisinlord.integrated_api.utils.GeneralUtils;
import com.craisinlord.integrated_api.world.structures.CeilingStructure;
import com.craisinlord.integrated_api.world.structures.JigsawStructure;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({CeilingStructure.class, JigsawStructure.class, GeneralUtils.class})
public abstract class IntegratedApiSolidColumnMixin {
    @ModifyExpressionValue(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/NoiseColumn;getBlock(I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private static BlockState antarchy$solidColumnBlock(@Nullable BlockState state) {
        return state == null ? Blocks.STONE.defaultBlockState() : state;
    }
}
