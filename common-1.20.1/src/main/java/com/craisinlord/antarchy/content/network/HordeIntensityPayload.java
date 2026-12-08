package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record HordeIntensityPayload(float intensity) implements CustomPacketPayload {
    public static final Type<HordeIntensityPayload> TYPE =
            new Type<>(Antarchy.id("horde_intensity"));
    public static final StreamCodec<ByteBuf, HordeIntensityPayload> STREAM_CODEC =
            ByteBufCodecs.FLOAT.map(HordeIntensityPayload::new, HordeIntensityPayload::intensity);

    @Override
    public Type<HordeIntensityPayload> type() {
        return TYPE;
    }
}
