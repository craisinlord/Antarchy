package com.craisinlord.antarchy.mixins;

import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BrushableBlockEntity.class)
public interface BrushableBlockEntityAccessor {
    @Accessor("coolDownEndsAtTick")
    void antarchy$setCoolDownEndsAtTick(long value);
}
