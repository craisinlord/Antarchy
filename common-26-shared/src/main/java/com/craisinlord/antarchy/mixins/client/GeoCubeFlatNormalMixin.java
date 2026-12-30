package com.craisinlord.antarchy.mixins.client;

import com.geckolib.cache.model.cuboid.GeoCube;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// geckolib gives both sides of a flat cube the same normal but 26.x already flips the light, so they z-fight
@Mixin(value = GeoCube.class, remap = false)
public abstract class GeoCubeFlatNormalMixin {
    @WrapWithCondition(method = "render", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/geckolib/util/RenderUtil;fixInvertedFlatCube(Lcom/geckolib/cache/model/cuboid/GeoCube;Lorg/joml/Vector3f;)V"))
    private boolean antarchy$keepOwnNormal(GeoCube cube, Vector3f normal) {
        return false;
    }
}
