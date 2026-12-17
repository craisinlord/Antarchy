package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.effect.KneelFlag;
import com.craisinlord.antarchy.content.util.SyncedEntityFlags;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LivingEntity.class)
public abstract class KneelFlagMixin implements KneelFlag {
    @Override
    public boolean antarchy$isKneeling() {
        return SyncedEntityFlags.get((LivingEntity) (Object) this, SyncedEntityFlags.Flag.KNEELING);
    }

    @Override
    public void antarchy$setKneeling(boolean kneeling) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.level().isClientSide()) {
            SyncedEntityFlags.set(entity, SyncedEntityFlags.Flag.KNEELING, kneeling);
        }
    }
}
