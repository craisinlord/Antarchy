package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.content.entity.kraken.KrakenFluidAccess;
import java.util.List;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(EntityFluidInteraction.class)
public abstract class KrakenFluidInteractionMixin implements KrakenFluidAccess {
    @Shadow
    @Final
    private List<?> fluidTrackers;

    @Shadow
    public abstract void visitedFluidDuringMovement(Fluid type);

    @Override
    public void antarchy$fillWater(double depth) {
        this.visitedFluidDuringMovement(Fluids.WATER);
        for (Object entry : this.fluidTrackers) {
            KrakenFluidTrackerAccessor tracker = (KrakenFluidTrackerAccessor) entry;
            if (tracker.antarchy$fluidType().value() == Fluids.WATER && tracker.antarchy$height() < depth) {
                tracker.antarchy$height(depth);
            }
        }
    }
}
