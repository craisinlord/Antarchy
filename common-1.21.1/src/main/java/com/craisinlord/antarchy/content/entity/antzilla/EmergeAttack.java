package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.boss.MotionPath;
import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import net.minecraft.world.phys.Vec3;

final class EmergeAttack extends AntzillaAttack {
    private static final double RADIUS = 14.0D;
    private static final double BREAKS_SURFACE = 3.2D;
    private static final double DEPTH = 9.0D;
    private static final double RIBS = 1.6D;
    private static final double CLIMBED = 6.5D;
    private static final double ROAR = 8.0D;

    EmergeAttack(AntzillaFight fight) {
        super(fight);
    }

    @Override
    protected AntzillaAction action() {
        return AntzillaAction.EMERGE;
    }

    @Override
    boolean interruptible() {
        return false;
    }

    @Override
    protected void script() {
        this.hold();
        Vec3 surface = this.fight.onCourtFloor(this.boss.home());
        this.climb(surface);
        this.boss.shake(0.35F, this.span(BREAKS_SURFACE + 1.0D));
        this.sound(AntzillaSounds.DIG, 4.0F, 0.5F);
        GroundMark mark = this.circle(surface, RADIUS, 0.0D, BREAKS_SURFACE, 0.0D);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.EMERGE, () -> {
            this.sound(AntzillaSounds.EMERGE, 4.0F, 0.6F);
            this.boss.shake(0.7F, 16);
            this.fight.effects().slam(surface, RADIUS * 0.7D);
        }));
        this.at(RIBS, this.boss::raiseRibs);
        this.at(ROAR, () -> {
            this.sound(AntzillaSounds.ROAR, 5.0F, 0.5F);
            this.boss.shake(0.5F, 24);
            this.boss.revealBossBar();
        });
    }

    private void climb(Vec3 surface) {
        Vec3 below = surface.add(0.0D, -DEPTH, 0.0D);
        long now = this.fight.now();
        this.boss.followPath(MotionPath.from(now, below)
                .to(this.tick(BREAKS_SURFACE - 0.6D) - now, below, MotionPath.Ease.LINEAR)
                .to(this.tick(CLIMBED) - now, surface, MotionPath.Ease.OUT)
                .build());
    }

    @Override
    protected void stop() {
        if (!this.ranToEnd()) {
            Vec3 surface = this.fight.onCourtFloor(this.boss.home());
            this.boss.teleportTo(surface.x, surface.y, surface.z);
            this.boss.raiseRibs();
            this.boss.revealBossBar();
        }
        this.boss.emerged();
    }
}
