package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.compat.entity.EntityReach;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class IrradiatedMobEffect extends MobEffect {
    private static final int BURN_INTERVAL_TICKS = 20;
    private static final float BURN = 1.0F;
    private static final double ARMOR_EATEN = -4.0D;

    public IrradiatedMobEffect() {
        super(MobEffectCategory.HARMFUL, 0x9AD13A);
        this.addAttributeModifier(Attributes.ARMOR, EntityReach.modifierId(Antarchy.id("irradiated_armor")).toString(), ARMOR_EATEN, AttributeModifier.Operation.ADDITION);
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        entity.hurt(AntarchyDamageTypes.source(entity.level(), AntarchyDamageTypes.IRRADIATED, null), BURN + amplifier);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % BURN_INTERVAL_TICKS == 0;
    }
}
