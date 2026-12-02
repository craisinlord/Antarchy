package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public record UltimateDungeonZonesPayload(List<Integer> bounds) implements CustomPacketPayload {
    public static final Type<UltimateDungeonZonesPayload> TYPE =
            new Type<>(new ResourceLocation(Antarchy.MODID, "ultimate_dungeon_zones"));
    public static final StreamCodec<ByteBuf, UltimateDungeonZonesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.bounds().size());
                for (int value : payload.bounds()) {
                    friendly.writeVarInt(value);
                }
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int size = Math.min(friendly.readVarInt(), 6 * 64);
                List<Integer> bounds = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    bounds.add(friendly.readVarInt());
                }
                return new UltimateDungeonZonesPayload(bounds);
            }
    );

    @Override
    public Type<UltimateDungeonZonesPayload> type() {
        return TYPE;
    }
}
