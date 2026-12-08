package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record EyeOfStormPrimaryPayload() implements CustomPacketPayload {
    public static final Type<EyeOfStormPrimaryPayload> TYPE = new Type<>(Antarchy.id("eye_of_storm_primary"));
    public static final StreamCodec<ByteBuf, EyeOfStormPrimaryPayload> STREAM_CODEC = StreamCodec.unit(new EyeOfStormPrimaryPayload());

    @Override
    public Type<EyeOfStormPrimaryPayload> type() {
        return TYPE;
    }
}
