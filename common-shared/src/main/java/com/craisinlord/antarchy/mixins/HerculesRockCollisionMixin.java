package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.hercules.HerculesRockEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class HerculesRockCollisionMixin {
    @ModifyExpressionValue(method = "collide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<VoxelShape> antarchy$collideWithHerculesRocks(List<VoxelShape> found, Vec3 movement) {
        Entity self = (Entity) (Object) this;
        return HerculesRockEntity.solidsNear(self, self.getBoundingBox().expandTowards(movement), found);
    }
}
