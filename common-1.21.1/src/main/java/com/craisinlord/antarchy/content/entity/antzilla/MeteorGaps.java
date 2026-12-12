package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.boss.ground.GroundMark;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

final class MeteorGaps {
    private static final double REACTION = 0.55D;
    private static final double SPRINT = 5.6D;
    private static final int RINGS = 4;
    private static final int DIRECTIONS = 16;

    private MeteorGaps() {
    }

    static boolean fair(AntzillaFight fight, Vec3 spot, double radius, long lands, double warning) {
        List<GroundMark> marks = new ArrayList<>(fight.marksLiveAt(lands));
        marks.add(GroundMark.circle(spot, radius, lands, lands));
        double run = SPRINT * Math.max(0.0D, warning - REACTION);
        for (Player player : fight.players()) {
            if (player.position().subtract(spot).horizontalDistance() <= radius + run && !escapes(player.position(), run, marks)) {
                return false;
            }
        }
        return true;
    }

    static boolean clear(AntzillaFight fight, Vec3 spot, double radius, long lands) {
        for (GroundMark mark : fight.marksLiveAt(lands)) {
            if (mark.contains(spot.x, spot.z, radius)) {
                return false;
            }
        }
        return true;
    }

    private static boolean escapes(Vec3 from, double run, List<GroundMark> marks) {
        for (int ring = 0; ring <= RINGS; ring++) {
            double distance = run * ring / RINGS;
            for (int step = 0; step < DIRECTIONS; step++) {
                Vec3 to = AntzillaFight.off(from, Math.PI * 2.0D * step / DIRECTIONS, distance);
                if (marks.stream().noneMatch(mark -> mark.contains(to.x, to.z, GroundMark.PLAYER_PADDING))) {
                    return true;
                }
            }
        }
        return false;
    }
}
