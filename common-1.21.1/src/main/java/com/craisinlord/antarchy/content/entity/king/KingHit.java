package com.craisinlord.antarchy.content.entity.king;

enum KingHit {
    BITE(1.6F, 0.9D),
    BEAM(1.35F, 0.2D),
    WIDE_BEAM(1.6F, 0.3D),
    SHOT(1.1F, 0.5D),
    RING(1.3F, 0.3D),
    CROSSED_RING(1.1F, 0.3D),
    PATCH(0.5F, 0.0D),
    BOLT(1.35F, 0.2D),
    CHAIN(1.35F, 0.2D),
    LAND(2.1F, 1.2D),
    WALL(2.1F, 0.4D),
    PASS(1.9F, 1.2D),
    FIRE(0.5F, 0.0D),
    FROST(0.8F, 0.1D);

    final float damage;
    final double knockback;

    KingHit(float damage, double knockback) {
        this.damage = damage;
        this.knockback = knockback;
    }
}
