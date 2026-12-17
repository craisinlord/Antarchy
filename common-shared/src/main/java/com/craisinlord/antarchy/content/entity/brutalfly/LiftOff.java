package com.craisinlord.antarchy.content.entity.brutalfly;

final class LiftOff extends BrutalflyAttack {
    LiftOff(BrutalflyFight fight) {
        super(fight);
    }

    @Override
    protected BrutalflyAction action() {
        return BrutalflyAction.FLY;
    }

    @Override
    protected void script() {
        this.boss.setLanded(false);
        this.until(Landings.climb(this, 0.0D));
    }
}
