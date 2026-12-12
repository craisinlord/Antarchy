package com.craisinlord.antarchy.content.entity.antzilla;

import com.craisinlord.antarchy.content.boss.ground.GroundSurface;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class AntzillaGround {
    static final double STEP_UP = 3.0D;
    private static final double LONGEST_DROP = 5.0D;
    private static final double STEP = 0.5D;

    private final Level level;

    AntzillaGround(Level level) {
        this.level = level;
    }

    double height(double x, double z, double near) {
        double height = GroundSurface.height(this.level, Mth.floor(x), Mth.floor(z), near);
        return Double.isNaN(height) ? near : height;
    }

    Vec3 onGround(double x, double z, double near) {
        return new Vec3(x, this.height(x, z, near), z);
    }

    Vec3 onGround(Vec3 at) {
        return this.onGround(at.x, at.z, at.y);
    }

    double reach(Vec3 from, double angle, double limit, Vec3 home, double court) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double last = from.y;
        double travelled = 0.0D;
        while (travelled < limit) {
            double x = from.x + sin * (travelled + STEP);
            double z = from.z + cos * (travelled + STEP);
            double height = GroundSurface.height(this.level, Mth.floor(x), Mth.floor(z), last);
            if (Double.isNaN(height) || height - last > STEP_UP || last - height > LONGEST_DROP) {
                break;
            }
            if (Mth.square(x - home.x) + Mth.square(z - home.z) > court * court) {
                break;
            }
            last = height;
            travelled += STEP;
        }
        return travelled;
    }
}
