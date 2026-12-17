package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenSpinAccess;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LivingEntity.class)
public abstract class KrakenSpinMixin implements KrakenSpinAccess {
    @Shadow
    protected int autoSpinAttackTicks;

    @Shadow
    protected abstract void setLivingEntityFlag(int flag, boolean set);

    @Override
    public void antarchy$stopSpin() {
        this.autoSpinAttackTicks = 0;
        this.setLivingEntityFlag(4, false);
    }
}
