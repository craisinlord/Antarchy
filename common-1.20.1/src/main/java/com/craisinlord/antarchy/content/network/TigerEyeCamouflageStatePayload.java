package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record TigerEyeCamouflageStatePayload(int entityId, boolean active, int blockStateId) implements CustomPacketPayload {
    public static final Type<TigerEyeCamouflageStatePayload> TYPE =
            new Type<>(Antarchy.id("tiger_eye_camouflage_state"));
    public static final StreamCodec<ByteBuf, TigerEyeCamouflageStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TigerEyeCamouflageStatePayload::entityId,
            ByteBufCodecs.BOOL, TigerEyeCamouflageStatePayload::active,
            ByteBufCodecs.VAR_INT, TigerEyeCamouflageStatePayload::blockStateId,
            TigerEyeCamouflageStatePayload::new
    );

    @Override
    public Type<TigerEyeCamouflageStatePayload> type() {
        return TYPE;
    }
}
