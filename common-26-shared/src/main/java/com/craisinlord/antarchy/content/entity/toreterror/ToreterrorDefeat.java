package com.craisinlord.antarchy.content.entity.toreterror;

import com.craisinlord.antarchy.content.AntarchySoundEvents;
import com.craisinlord.antarchy.content.entity.ToreterrorEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.phys.Vec3;

final class ToreterrorDefeat {
    private static final int[] COUGHS = {9, 20};
    private static final int THUD = 39;
    private static final int GATHER_FROM = 2;
    private static final int GATHER_INTERVAL = 20;
    private static final int MOURNERS = 5;
    private static final double TURTLE_RANGE = 32.0D;
    private static final double TURTLE_CIRCLE = 4.6D;
    private static final double TURTLE_SPEED = 1.4D;

    private final ToreterrorEntity boss;
    private final ToreterrorEffects effects;
    private List<Turtle> mourners = List.of();

    ToreterrorDefeat(ToreterrorEntity boss, ToreterrorEffects effects) {
        this.boss = boss;
        this.effects = effects;
    }

    void tick(int tick) {
        for (int i = 0; i < COUGHS.length; i++) {
            if (tick == COUGHS[i]) {
                this.cough(i);
            }
        }
        if (tick == THUD) {
            this.effects.land(this.boss.position(), 2.4D);
            this.boss.sound(AntarchySoundEvents.TORETERROR_JUMP_LAND.get(), 2.5F, 0.6F);
            this.boss.shake(0.7F, 10);
        }
        if (tick == GATHER_FROM) {
            this.mourners = this.boss.level().getEntitiesOfClass(Turtle.class, this.boss.getBoundingBox().inflate(TURTLE_RANGE)).stream()
                    .sorted(Comparator.comparingDouble(this.boss::distanceToSqr)).limit(MOURNERS).toList();
        }
        if (tick >= GATHER_FROM && (tick - GATHER_FROM) % GATHER_INTERVAL == 0) {
            this.gather();
        }
        if (tick == ToreterrorAction.DEFEAT.length() - 1) {
            this.effects.dust(this.boss.position(), 2.4D);
        }
    }

    private void cough(int index) {
        boolean last = index == COUGHS.length - 1;
        Vec3 facing = this.boss.facing();
        Vec3 muzzle = this.boss.position().add(facing.scale(last ? 1.7D : 3.0D)).add(0.0D, last ? 4.5D : 3.3D, 0.0D);
        this.effects.cough(muzzle, facing.add(0.0D, last ? 1.2D : 0.4D, 0.0D).normalize());
        this.boss.sound(AntarchySoundEvents.TORETERROR_SPUTTER.get(), 2.2F, 0.9F - index * 0.1F);
    }

    private void gather() {
        for (int i = 0; i < this.mourners.size(); i++) {
            Turtle turtle = this.mourners.get(i);
            if (!turtle.isAlive()) {
                continue;
            }
            Vec3 from = turtle.position().subtract(this.boss.position()).multiply(1.0D, 0.0D, 1.0D);
            if (from.length() > TURTLE_CIRCLE + 0.8D) {
                double angle = Math.atan2(from.x, from.z) + (i - 2) * 0.15D;
                Vec3 spot = this.boss.position().add(Math.sin(angle) * TURTLE_CIRCLE, 0.0D, Math.cos(angle) * TURTLE_CIRCLE);
                turtle.getNavigation().moveTo(spot.x, spot.y, spot.z, TURTLE_SPEED);
            } else {
                turtle.getNavigation().stop();
                turtle.getLookControl().setLookAt(this.boss);
            }
        }
    }
}
