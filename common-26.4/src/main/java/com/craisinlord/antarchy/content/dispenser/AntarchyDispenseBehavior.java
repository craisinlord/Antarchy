package com.craisinlord.antarchy.content.dispenser;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.dispenser.DispenseBehavior;

abstract class AntarchyDispenseBehavior implements DispenseBehavior {
    @Override
    public final MapCodec<? extends DispenseBehavior> codec() {
        return MapCodec.unit(this);
    }
}
