package com.craisinlord.antarchy.content.client.renderer;

import com.craisinlord.antarchy.content.block.entity.BroodWombBlockEntity;
import com.craisinlord.antarchy.content.brood.BroodBirth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class BroodWombUnborn {
    @Nullable
    private ResourceLocation type;
    @Nullable
    private LivingEntity bug;

    void draw(BroodWombBlockEntity womb, BroodBirth birth, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        LivingEntity shown = this.bug(womb.getLevel(), womb.unborn());
        if (shown == null) {
            return;
        }
        float yaw = birth.yaw();
        shown.tickCount = (int) (womb.getLevel().getGameTime() & Integer.MAX_VALUE);
        shown.setYRot(yaw);
        shown.yRotO = yaw;
        shown.yBodyRot = yaw;
        shown.yBodyRotO = yaw;
        shown.yHeadRot = yaw;
        shown.yHeadRotO = yaw;
        float scale = birth.scale(shown.getBbWidth(), shown.getBbHeight());
        var feet = birth.feet(shown.getBbWidth(), shown.getBbHeight());
        poseStack.pushPose();
        float middle = shown.getBbHeight() * scale * 0.5F;
        poseStack.translate(feet.x, feet.y + middle, feet.z);
        poseStack.mulPose(birth.tilt());
        poseStack.translate(0.0F, -middle, 0.0F);
        poseStack.scale(scale, scale, scale);
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(shown)
                .render(shown, yaw, partialTick, poseStack, buffers, birth.insideSac() ? LightTexture.FULL_BRIGHT : light);
        poseStack.popPose();
    }

    @Nullable
    private LivingEntity bug(@Nullable Level level, @Nullable ResourceLocation wanted) {
        if (level == null || wanted == null) {
            return null;
        }
        if (this.bug == null || this.bug.level() != level || !wanted.equals(this.type)) {
            this.type = wanted;
            this.bug = BuiltInRegistries.ENTITY_TYPE.getOptional(wanted).map(found -> found.create(level))
                    .filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast).orElse(null);
        }
        return this.bug;
    }
}
