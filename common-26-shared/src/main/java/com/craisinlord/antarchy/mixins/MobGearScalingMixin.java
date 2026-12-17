package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.MobGearScaling;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobGearScalingMixin {
    @Unique
    private EntitySpawnReason antarchy$gearSpawnReason;

    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void antarchy$rememberSpawnReason(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason spawnReason,
            SpawnGroupData spawnGroupData, CallbackInfoReturnable<SpawnGroupData> cir) {
        this.antarchy$gearSpawnReason = spawnReason;
    }

    @Inject(method = "populateDefaultEquipmentEnchantments", at = @At("TAIL"))
    private void antarchy$scaleGear(ServerLevelAccessor level, RandomSource random, DifficultyInstance difficulty, CallbackInfo ci) {
        EntitySpawnReason spawnReason = this.antarchy$gearSpawnReason;
        this.antarchy$gearSpawnReason = null;
        if (spawnReason != null) {
            MobGearScaling.equip((Mob) (Object) this, level, spawnReason);
        }
    }
}
