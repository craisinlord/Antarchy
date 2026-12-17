package com.craisinlord.antarchy.content.brood;

import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

public final class BroodCathedralMap {
    private static final int SEARCH_RADIUS = 50;
    private static final byte SCALE = 2;

    private BroodCathedralMap() {
    }

    @Nullable
    public static ItemStack draw(ServerLevel level, BlockPos from) {
        BlockPos cathedral = level.findNearestMapStructure(AntarchyTags.Structures.ON_BROOD_CATHEDRAL_MAPS, from, SEARCH_RADIUS, true);
        if (cathedral == null) {
            return null;
        }
        ItemStack map = MapItem.create(level, cathedral.getX(), cathedral.getZ(), SCALE, true, true);
        MapItemSavedData.addTargetDecoration(map, cathedral, "+", MapDecorationTypes.RED_X);
        map.set(DataComponents.ITEM_NAME, Component.translatable("filled_map.antarchy.brood_cathedral"));
        var id = map.get(DataComponents.MAP_ID);
        MapItemSavedData data = MapItem.getSavedData(map, level);
        if (id != null && data != null) {
            level.setMapData(id, data.locked());
        }
        return map;
    }
}
