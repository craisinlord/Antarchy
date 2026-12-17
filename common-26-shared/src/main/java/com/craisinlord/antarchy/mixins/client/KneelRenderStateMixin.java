package com.craisinlord.antarchy.mixins.client;

import com.craisinlord.antarchy.content.client.KneelRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class KneelRenderStateMixin implements KneelRenderState {
    @Unique
    private float antarchy$kneel;
    @Unique
    private float antarchy$yaw;

    @Override
    public float antarchy$kneelAmount() {
        return this.antarchy$kneel;
    }

    @Override
    public float antarchy$kneelYaw() {
        return this.antarchy$yaw;
    }

    @Override
    public void antarchy$setKneel(float amount, float yaw) {
        this.antarchy$kneel = amount;
        this.antarchy$yaw = yaw;
    }
}
