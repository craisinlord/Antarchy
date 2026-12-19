package com.craisinlord.antarchy.content.client;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.SkulkingFrightEntity;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;

public final class FrightWingSounds {
    private static final double HEARD_FROM = 24.0D;
    private static final int MOST_LOOPS = 6;
    private static final Map<SkulkingFrightEntity, Loop> LOOPS = new HashMap<>();

    private FrightWingSounds() {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            LOOPS.clear();
            return;
        }
        if (mc.isPaused() || mc.level.getGameTime() % 2L != 0L) {
            return;
        }
        LOOPS.values().removeIf(loop -> loop.isStopped() || !mc.getSoundManager().isActive(loop));
        if (LOOPS.size() >= MOST_LOOPS) {
            return;
        }
        List<SkulkingFrightEntity> heard = mc.level.getEntitiesOfClass(SkulkingFrightEntity.class, mc.player.getBoundingBox().inflate(HEARD_FROM),
                fright -> fright.beatsWings() && !LOOPS.containsKey(fright));
        heard.stream().sorted(Comparator.comparingDouble(mc.player::distanceToSqr)).limit(MOST_LOOPS - LOOPS.size()).forEach(fright -> {
            Loop loop = new Loop(fright);
            LOOPS.put(fright, loop);
            mc.getSoundManager().play(loop);
        });
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float LOUDEST = 0.8F;
        private static final float RISE = 0.2F;

        private final SkulkingFrightEntity fright;

        private Loop(SkulkingFrightEntity fright) {
            super(AntarchySoundEvents.SKULKING_FRIGHT_FLY_LOOP.get(), SoundSource.HOSTILE, fright.getRandom());
            this.fright = fright;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0F;
            this.pitch = 0.95F + fright.getRandom().nextFloat() * 0.1F;
            this.follow();
        }

        private void follow() {
            this.x = this.fright.getX();
            this.y = this.fright.getY() + this.fright.getBbHeight() * 0.5D;
            this.z = this.fright.getZ();
        }

        @Override
        public void tick() {
            if (this.fright.isRemoved() || this.fright.level() != Minecraft.getInstance().level || !this.fright.beatsWings()) {
                this.stop();
                return;
            }
            this.follow();
            this.volume = Math.min(LOUDEST, this.volume + RISE);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
