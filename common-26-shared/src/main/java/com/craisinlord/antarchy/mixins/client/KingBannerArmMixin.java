package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.util.AntarchyLivingRenderStateAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class KingBannerArmMixin {
    @Unique
    private static final float ANTARCHY$RAISED = -1.2F;

    @Shadow
    @Final
    public ModelPart rightArm;
    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void antarchy$holdBannerUp(HumanoidRenderState state, CallbackInfo ci) {
        if (((AntarchyLivingRenderStateAccess) state).antarchy$isHoldingKingBanner()) {
            ModelPart arm = state.mainArm == HumanoidArm.RIGHT ? this.leftArm : this.rightArm;
            arm.xRot = ANTARCHY$RAISED;
            arm.yRot = 0.0F;
            arm.zRot = 0.0F;
        }
    }
}
