package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.HoverboardEntity;
import com.craisinlord.antarchy.content.entity.MobGearScaling;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(TrialSpawner.class)
public abstract class TrialSpawnerHoverboardMixin {
    @WrapOperation(method = "spawnMob", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;tryAddFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean antarchy$hoverboardRider(ServerLevel level, Entity entity, Operation<Boolean> original) {
        MobGearScaling.equipTrialSpawn(entity);
        boolean added = original.call(level, entity);
        if (added && entity instanceof Mob mob) {
            Optional<SpawnData> spawnData = ((TrialSpawnerDataAccessor) ((TrialSpawner) (Object) this).getStateData()).antarchy$getNextSpawnData();
            float chance = spawnData.map(data -> data.entityToSpawn().getFloatOr("AntarchyHoverboard", 0.0F)).orElse(0.0F);
            if (chance > 0.0F && mob.getRandom().nextFloat() < chance && !mob.isInWater()) {
                HoverboardEntity.mountOnNewBoard(mob, level);
            }
        }
        return added;
    }
}
