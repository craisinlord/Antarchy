package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import net.minecraft.server.level.ServerLevel;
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
        this.addAttributeModifier(Attributes.MOVEMENT_SPEED, Antarchy.id("emperor_venom_slow"), SLOWED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity.getHealth() > SPARED_HEALTH) {
            entity.hurtServer(level, entity.damageSources().magic(), BITE + amplifier);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % BITE_INTERVAL_TICKS == 0;
    }
}
