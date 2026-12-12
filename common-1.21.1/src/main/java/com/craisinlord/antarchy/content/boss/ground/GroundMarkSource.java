package com.craisinlord.antarchy.content.boss.ground;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

public interface GroundMarkSource {
    List<GroundMark> groundMarks();

    default boolean marksGround(GroundMark mark, Level level, BlockPos floor) {
        return true;
    }
}
