package com.craisinlord.antarchy.content.entity.queen;

enum QueenHit {
    BITE(2.0F, 0.9D, false),
    JAWS(1.7F, 0.5D, false),
    BEAM(0.7F, 0.4D, true),
    FOLD(0.9F, 0.4D, true),
    SHELL(0.9F, 0.6D, true),
    DROP(2.4F, 1.1D, false),
    BURST(2.1F, 1.0D, true),
    FIREBALL(1.3F, 0.5D, true),
    RAIN(1.4F, 0.6D, true),
    GROUNDED(1.6F, 0.7D, true),
    FROZEN(1.2F, 0.3D, true),
    DASH(2.2F, 1.3D, false),
    RAM(1.7F, 1.0D, false),
    SWEEP(1.1F, 0.8D, true),
    WAVE(2.3F, 1.6D, true),
    SCREECH(1.0F, 1.2D, true),
    FLAME(0.35F, 0.0D, true);

    final float damage;
    final double knockback;
    final boolean magic;

    QueenHit(float damage, double knockback, boolean magic) {
        this.damage = damage;
        this.knockback = knockback;
        this.magic = magic;
    }
}
