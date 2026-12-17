package com.craisinlord.antarchy.content.entity.toreterror;

import java.util.function.Function;

enum ToreterrorMove {
    SWEEP(SweepAttack::new),
    CANNON(CannonAttack::new),
    MORTAR(MortarAttack::new),
    RICOCHET(RicochetAttack::new),
    SKYFALL(SkyfallAttack::new),
    TRIPLE(TripleSkyfallAttack::new),
    GEYSERS(GeyserAttack::new),
    TOSS(BomberTossAttack::new);

    private final Function<ToreterrorFight, ToreterrorAttack> factory;

    ToreterrorMove(Function<ToreterrorFight, ToreterrorAttack> factory) {
        this.factory = factory;
    }

    ToreterrorAttack create(ToreterrorFight fight) {
        return this.factory.apply(fight);
    }
}
