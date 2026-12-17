package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.anthology.time.TimeDilationApi;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityPortraitWidget.class)
public abstract class InventoryScreenRotationBypassMixin {
    @WrapMethod(method = "extractRenderState")
    private static EntityRenderState antarchy$extractWithoutRotation(Entity entity, Operation<EntityRenderState> original) {
        TimeDilationApi.enterRotationBypass();
        try {
            return original.call(entity);
        } finally {
            TimeDilationApi.exitRotationBypass();
        }
    }
}
