package com.craisinlord.antarchy.content.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.level.Level;

public abstract class GlidingEntity extends Entity {
    private final InterpolationHandler glide = new InterpolationHandler(this);

    protected GlidingEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override
    public InterpolationHandler getInterpolation() {
        return this.glide;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            this.glide.interpolate();
        }
    }
}
