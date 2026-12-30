package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.anthology.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class StrayMeteors {
    private static final int SHORTEST_GAP = 70;
    private static final int GAP_SPREAD = 60;
    private static final double FALL = 1.7D;
    private static final double RADIUS = 3.0D;
    private static final double ACID_SECONDS = 4.0D;
    private static final double KEEP_FROM_BOSS = 9.0D;
    private static final int POOL_PUFF_TICKS = 4;
    private static final int POOL_PUFF = 6;

    private final AntzillaFight fight;
    private long next;
    private final List<Pool> pools = new ArrayList<>();

    StrayMeteors(AntzillaFight fight) {
        this.fight = fight;
    }

    void tick() {
        long now = this.fight.now();
        this.pools.removeIf(pool -> now > pool.until());
        if (now % POOL_PUFF_TICKS == 0) {
            for (Pool pool : this.pools) {
                this.fight.effects().acid(pool.at(), pool.radius(), POOL_PUFF);
            }
        }
        if (now < this.next || this.fight.feeding().feasting() || this.fight.boss().action() == AntzillaAction.PULSE) {
            return;
        }
        this.next = now + SHORTEST_GAP + this.fight.random().nextInt(GAP_SPREAD);
        List<Player> players = this.fight.players();
        if (players.isEmpty()) {
            return;
        }
        Player near = players.get(this.fight.random().nextInt(players.size()));
        double angle = this.fight.random().nextDouble() * Math.PI * 2.0D;
        Vec3 spot = this.fight.onFloor(AntzillaFight.off(near.position(), angle, 3.0D + this.fight.random().nextDouble() * 6.0D));
        long lands = now + Math.round(FALL * AntzillaFight.TICKS);
        AntzillaEntity boss = this.fight.boss();
        if (spot.subtract(boss.position()).horizontalDistance() < KEEP_FROM_BOSS
                || !MeteorGaps.clear(this.fight, spot, RADIUS, lands) || !MeteorGaps.fair(this.fight, spot, RADIUS, lands, FALL)) {
            return;
        }
        Vec3 sky = spot.add((this.fight.random().nextDouble() - 0.5D) * 12.0D, 40.0D, (this.fight.random().nextDouble() - 0.5D) * 12.0D);
        this.fight.addProp(AntzillaMissileEntity.shot(this.fight.level(), AntzillaMissileEntity.Kind.METEOR, sky, spot, (int) (lands - now)));
        GroundMark mark = GroundMark.circle(spot, RADIUS, now, lands);
        this.fight.strike(new AntzillaStrike(mark, AntzillaStrike.Kind.METEOR, () -> this.landed(spot, lands)));
    }

    private void landed(Vec3 spot, long lands) {
        this.fight.effects().blast(spot, RADIUS);
        this.fight.boss().sound(AntzillaSounds.LAND.get(), 2.0F, 1.0F);
        this.fight.effects().acidPool(spot);
        this.pool(spot, RADIUS, lands, ACID_SECONDS);
    }

    void pool(Vec3 spot, double radius, long lands, double seconds) {
        int hold = (int) Math.round(seconds * AntzillaFight.TICKS);
        GroundMark acid = new GroundMark(GroundMark.Shape.CIRCLE, spot.x, spot.y, spot.z, (float) radius, 0.0F, 0.0F, lands, lands, hold, 0.0F, -1);
        this.fight.strike(new AntzillaStrike(acid, AntzillaStrike.Kind.ACID, null).unmarked());
        this.pools.add(new Pool(spot, radius, lands + hold));
    }

    private record Pool(Vec3 at, double radius, long until) {
    }
}
