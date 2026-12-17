package com.craisinlord.antarchy.content.effect;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.damage.AntarchyDamageTypes;
import net.minecraft.server.level.ServerLevel;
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
        this.addAttributeModifier(Attributes.ARMOR, Antarchy.id("irradiated_armor"), ARMOR_EATEN, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        entity.hurtServer(level, AntarchyDamageTypes.source(level, AntarchyDamageTypes.IRRADIATED, null), BURN + amplifier);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % BURN_INTERVAL_TICKS == 0;
    }
}
