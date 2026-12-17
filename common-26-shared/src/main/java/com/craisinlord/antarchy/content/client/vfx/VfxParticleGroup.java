package com.craisinlord.antarchy.content.client.vfx;

import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticleGroupRenderState;

public final class VfxParticleGroup extends ParticleGroup<Particle> {
    private final VfxRenderState state = new VfxRenderState();

    public VfxParticleGroup(ParticleEngine engine) {
        super(engine);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTick) {
        this.state.restart();
        for (Particle particle : this.particles) {
            if (particle instanceof VfxRenderable renderable && frustum.isVisible(particle.getBoundingBox())) {
                renderable.extract(this.state, camera, partialTick);
            }
        }
        return this.state;
    }
}

