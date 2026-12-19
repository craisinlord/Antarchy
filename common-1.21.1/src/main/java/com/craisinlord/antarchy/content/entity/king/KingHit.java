package com.craisinlord.antarchy.content.entity.king;

enum KingHit {
    BITE(1.6F, 0.9D, false),
    BEAM(0.8F, 0.2D, true),
    WIDE_BEAM(1.0F, 0.3D, true),
    SHOT(1.1F, 0.5D, true),
    RING(1.0F, 0.3D, true),
    CROSSED_RING(0.9F, 0.3D, true),
    PATCH(0.35F, 0.0D, true),
    BOLT(1.2F, 0.2D, true),
    CHAIN(1.1F, 0.2D, true),
    LAND(2.1F, 1.2D, false),
    WALL(2.1F, 0.4D, false),
    PASS(1.9F, 1.2D, false),
    FIRE(0.35F, 0.0D, true),
    FROST(0.6F, 0.1D, true);

    final float damage;
    final double knockback;
    final boolean magic;

    KingHit(float damage, double knockback, boolean magic) {
        this.damage = damage;
        this.knockback = knockback;
        this.magic = magic;
    }
}
