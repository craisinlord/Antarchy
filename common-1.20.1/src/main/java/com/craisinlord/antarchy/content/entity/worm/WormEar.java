package com.craisinlord.antarchy.content.entity.worm;

import com.craisinlord.antarchy.content.entity.WormEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;

public final class WormEar implements GameEventListener {
    private static final int FAR = 16;
    private static final double WALK = 10.0D;

    private final WormEntity worm;
    private final PositionSource source;

    public WormEar(WormEntity worm) {
        this.worm = worm;
        this.source = new EntityPositionSource(worm, 0.5F);
    }

    @Override
    public PositionSource getListenerSource() {
        return this.source;
    }

    @Override
    public int getListenerRadius() {
        return FAR;
    }

    @Override
    public boolean handleGameEvent(ServerLevel level, GameEvent event, GameEvent.Context context, Vec3 at) {
        if (!this.worm.isAlive() || !this.canFeel(event, context.sourceEntity(), at)) {
            return false;
        }
        this.worm.hunt().hear(at, context.sourceEntity());
        return true;
    }

    private boolean canFeel(GameEvent event, Entity maker, Vec3 at) {
        if (event == GameEvent.STEP || event == GameEvent.HIT_GROUND) {
            if (!(maker instanceof Player player) || player.isCreative() || player.isSpectator()
                    || player.isShiftKeyDown() || WormLoam.isOnSlime(player)) {
                return false;
            }
            return event == GameEvent.HIT_GROUND || player.isSprinting()
                    || at.distanceToSqr(this.worm.position()) <= WALK * WALK;
        }
        if (event == GameEvent.BLOCK_DESTROY || event == GameEvent.BLOCK_PLACE) {
            return maker instanceof Player player && !player.isCreative();
        }
        return event == GameEvent.PROJECTILE_LAND || event == GameEvent.EXPLODE;
    }
}
