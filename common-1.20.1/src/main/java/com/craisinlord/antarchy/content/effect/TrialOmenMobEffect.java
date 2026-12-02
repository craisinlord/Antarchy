package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.content.block.ultimatetrial.UltimateTrialRegistry;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public final class TrialOmenMobEffect extends MobEffect {
    public TrialOmenMobEffect() {
        super(MobEffectCategory.NEUTRAL, 1484454);
    }

    @Override
    public void addAttributeModifiers(LivingEntity entity, AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(entity, attributes, amplifier);
        if (!entity.level().isClientSide) {
            entity.level().playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    UltimateTrialRegistry.TRIAL_OMEN_APPLY.get(), entity.getSoundSource(), 1.0F, 1.0F);
        }
    }
}
