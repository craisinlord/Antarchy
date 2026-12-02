package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public record UltimateDungeonZonesPayload(List<Integer> bounds) implements CustomPacketPayload {
    public static final Type<UltimateDungeonZonesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "ultimate_dungeon_zones"));
    public static final StreamCodec<ByteBuf, UltimateDungeonZonesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(6 * 64)), UltimateDungeonZonesPayload::bounds,
            UltimateDungeonZonesPayload::new
    );

    @Override
    public Type<UltimateDungeonZonesPayload> type() {
        return TYPE;
    }
}
