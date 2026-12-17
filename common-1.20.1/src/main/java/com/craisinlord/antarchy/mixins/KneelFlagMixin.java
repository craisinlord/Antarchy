package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.effect.KneelFlag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class KneelFlagMixin implements KneelFlag {
    @Unique
    private static final EntityDataAccessor<Boolean> ANTARCHY_KNEELING =
            SynchedEntityData.defineId(LivingEntity.class, EntityDataSerializers.BOOLEAN);

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void antarchy$defineKneeling(CallbackInfo ci) {
        ((LivingEntity) (Object) this).getEntityData().define(ANTARCHY_KNEELING, false);
    }

    @Override
    public boolean antarchy$isKneeling() {
        return ((LivingEntity) (Object) this).getEntityData().get(ANTARCHY_KNEELING);
    }

    @Override
    public void antarchy$setKneeling(boolean kneeling) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.level().isClientSide && entity.getEntityData().get(ANTARCHY_KNEELING) != kneeling) {
            entity.getEntityData().set(ANTARCHY_KNEELING, kneeling);
        }
    }
}
