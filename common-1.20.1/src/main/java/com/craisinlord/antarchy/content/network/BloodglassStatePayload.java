package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record BloodglassStatePayload(int shieldsActive, int shieldsMax) implements CustomPacketPayload {
    public static final Type<BloodglassStatePayload> TYPE =
            new Type<>(Antarchy.id("bloodglass_state"));
    public static final StreamCodec<ByteBuf, BloodglassStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BloodglassStatePayload::shieldsActive,
            ByteBufCodecs.VAR_INT, BloodglassStatePayload::shieldsMax,
            BloodglassStatePayload::new
    );

    @Override
    public Type<BloodglassStatePayload> type() {
        return TYPE;
    }
}
