package com.craisinlord.antarchy.mixins;

import net.minecraft.core.Holder;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.entity.EntityFluidInteraction$Tracker")
public interface KrakenFluidTrackerAccessor {
    @Accessor("fluidType")
    Holder<Fluid> antarchy$fluidType();

    @Accessor("height")
    double antarchy$height();

    @Accessor("height")
    void antarchy$height(double height);
}
