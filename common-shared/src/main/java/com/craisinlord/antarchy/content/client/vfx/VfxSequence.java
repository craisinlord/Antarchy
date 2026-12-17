package com.craisinlord.antarchy.content.client.vfx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;

final class VfxSequence extends NoRenderParticle implements VfxKeyed {
    static final String PREFIX = "#";
    private static final double STEP = 0.05D;
    private static final double FADE = 0.25D;
    private static final int LOOP_WATCH_TICKS = 20;

    private final VfxTimeline timeline;
    private final VfxOptions options;
    private final List<VfxEmitter> started = new ArrayList<>();
    private double time;
    private int next;
    private int sinceMove;
    private boolean stopped;

    VfxSequence(ClientLevel level, double x, double y, double z, VfxTimeline timeline, VfxOptions options) {
        super(level, x, y, z);
        this.timeline = timeline;
        this.options = options;
        this.lifetime = Integer.MAX_VALUE;
        VfxEmitter.join(options.key(), this);
    }

    @Override
    public void tick() {
        if (this.stopped) {
            this.end();
            return;
        }
        this.time += STEP;
        VfxTimeline line = this.timeline;
        while (this.next < line.times().length && line.times()[this.next] <= this.time + 1.0E-6D) {
            this.start(this.next++);
        }
        if (line.hasCut() && this.time >= line.cut()) {
            this.fade(line.fade() > 0.0D ? line.fade() : FADE);
            return;
        }
        if (line.loop() && this.options.key() != 0 && ++this.sinceMove > LOOP_WATCH_TICKS) {
            this.fade(FADE);
            return;
        }
        if (this.next >= line.times().length && this.time >= line.length()) {
            if (!line.loop()) {
                this.end();
                return;
            }
            this.time -= line.length();
            this.next = 0;
            this.started.removeIf(emitter -> !emitter.isAlive());
        }
    }

    private void start(int index) {
        String effect = this.timeline.effects()[index];
        double[] tuning = this.timeline.tuning()[index];
        VfxEffect fx = VfxEffect.get(effect, false);
        if (fx == null) {
            return;
        }
        if (fx.ground) {
            Minecraft.getInstance().particleEngine.add(new VfxGround(this.level, this.x, this.y, this.z, fx, this.options,
                    this.options.scale() * tuning[0], tuning[1] * VfxEmitter.budget(effect)));
            return;
        }
        VfxEmitter emitter = new VfxEmitter(this.level, this.x, this.y, this.z, fx, this.options,
                tuning[0], tuning[1] * VfxEmitter.budget(effect), tuning[2]);
        this.started.add(emitter);
        Minecraft.getInstance().particleEngine.add(emitter);
    }

    private void end() {
        this.remove();
        VfxEmitter.leave(this.options.key(), this);
    }

    @Override
    public void moveTo(double x, double y, double z) {
        this.setPos(x, y, z);
        this.sinceMove = 0;
    }

    @Override
    public void stop() {
        this.stopped = true;
    }

    @Override
    public void fade(double seconds) {
        this.stopped = true;
        this.started.forEach(emitter -> emitter.fade(seconds));
        this.end();
    }

    @Override
    public boolean livesIn(ClientLevel level) {
        return this.isAlive() && this.level == level;
    }
}
