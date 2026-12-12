package com.craisinlord.antarchy.content.entity.king;

enum KingHit {
    BITE(2.0F, 0.9D, false),
    STOMP(2.2F, 1.2D, false),
    SPIKE(1.5F, 0.4D, true),
    WALL(1.3F, 0.3D, true),
    BOLT(1.5F, 0.3D, true),
    JUMP(1.0F, 0.2D, true),
    FIREBALL(1.4F, 0.6D, true),
    ICEBALL(1.3F, 0.5D, true),
    EDICT(1.6F, 0.8D, false),
    FLAMES(0.6F, 0.1D, true),
    CHARGE(2.4F, 1.6D, false),
    GRID(1.4F, 0.3D, true),
    CLOUD(1.5F, 0.3D, true),
    DIVE(2.6F, 1.4D, false);

    final float damage;
    final double knockback;
    final boolean magic;

    KingHit(float damage, double knockback, boolean magic) {
        this.damage = damage;
        this.knockback = knockback;
        this.magic = magic;
    }
}
