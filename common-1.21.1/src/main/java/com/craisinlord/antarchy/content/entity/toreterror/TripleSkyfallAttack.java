package com.craisinlord.antarchy.content.entity.toreterror;

import java.util.List;

final class TripleSkyfallAttack extends SkyfallAttack {
    TripleSkyfallAttack(ToreterrorFight fight) {
        super(fight, 3.6D, 3, List.of(
                new SkyDrop(fight, 32, 76, 104, 4.5D, 46.0D, 15.0D),
                new SkyDrop(fight, 107, 134, 162, 4.5D, 46.0D, 15.0D),
                new SkyDrop(fight, 165, 210, 252, 8.0D, 70.0D, 24.0D)));
    }

    @Override
    protected ToreterrorAction action() {
        return ToreterrorAction.TRIPLE;
    }
}
