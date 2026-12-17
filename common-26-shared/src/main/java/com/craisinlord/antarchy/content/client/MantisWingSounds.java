package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.entity.AlphaMantisEntity;
import com.craisinlord.antarchy.content.entity.MantisEntity;
import com.craisinlord.antarchy.content.entity.mantis.MantisSounds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

public final class MantisWingSounds {
    private static final double HEARD_FROM = 32.0D;
    private static final int SCAN_TICKS = 2;
    private static final Map<MantisEntity, Loop> LOOPS = new HashMap<>();

    private MantisWingSounds() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            LOOPS.clear();
            return;
        }
        if (mc.isPaused() || mc.level.getGameTime() % SCAN_TICKS != 0L) {
            return;
        }
        LOOPS.values().removeIf(loop -> loop.isStopped() || !mc.getSoundManager().isActive(loop));
        for (MantisEntity mantis : mc.level.getEntitiesOfClass(MantisEntity.class, mc.player.getBoundingBox().inflate(HEARD_FROM), other -> other.beatsWings(0.0F))) {
            if (!LOOPS.containsKey(mantis)) {
                Loop loop = new Loop(mantis);
                LOOPS.put(mantis, loop);
                mc.getSoundManager().play(loop);
            }
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float RISE = 0.2F;
        private static final float FALL = 0.12F;
        private static final double FASTEST = 1.2D;
        private static final float PITCH_FOR_SPEED = 0.18F;

        private final MantisEntity mantis;
        private final float loudest;
        private float share;

        private Loop(MantisEntity mantis) {
            super((mantis instanceof AlphaMantisEntity ? MantisSounds.WINGS : MantisSounds.SMALL_WINGS).get(), SoundSource.HOSTILE, mantis.getRandom());
            this.mantis = mantis;
            this.loudest = mantis instanceof AlphaMantisEntity ? 1.6F : 0.7F;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0F;
            this.follow();
        }

        private void follow() {
            this.x = this.mantis.getX();
            this.y = this.mantis.getY() + this.mantis.getBbHeight() * 0.5D;
            this.z = this.mantis.getZ();
        }

        @Override
        public void tick() {
            boolean beating = !this.mantis.isRemoved() && this.mantis.level() == Minecraft.getInstance().level && this.mantis.beatsWings(0.0F);
            this.share = Math.clamp(this.share + (beating ? RISE : -FALL), 0.0F, 1.0F);
            if (!beating && this.share <= 0.0F) {
                this.stop();
                return;
            }
            this.follow();
            this.volume = this.loudest * this.share;
            double speed = Math.sqrt(this.mantis.distanceToSqr(this.mantis.xo, this.mantis.yo, this.mantis.zo));
            float wanted = 1.0F + PITCH_FOR_SPEED * (float) Math.min(1.0D, speed / FASTEST);
            this.pitch = Mth.lerp(0.25F, this.pitch, wanted);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
