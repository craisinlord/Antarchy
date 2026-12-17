package com.craisinlord.antarchy.content.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class EmperorVenomMobEffect extends MobEffect {
    private static final int BITE_INTERVAL_TICKS = 30;
    private static final float BITE = 1.0F;
    private static final float SPARED_HEALTH = 2.0F;
    private static final double SLOWED = -0.15D;

    public EmperorVenomMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x9BC53D);
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, "5C0E2B8F-6B0D-4E83-9B52-9A6A2C3F7D41", SLOWED, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() > SPARED_HEALTH) {
            entity.hurt(entity.damageSources().magic(), BITE + amplifier);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % BITE_INTERVAL_TICKS == 0;
    }
}
