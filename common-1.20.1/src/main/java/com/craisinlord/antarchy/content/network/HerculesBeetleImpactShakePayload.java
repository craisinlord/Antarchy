package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record HerculesBeetleImpactShakePayload(int durationTicks) implements CustomPacketPayload {
    public static final Type<HerculesBeetleImpactShakePayload> TYPE =
            new Type<>(Antarchy.id("hercules_beetle_impact_shake"));
    public static final StreamCodec<ByteBuf, HerculesBeetleImpactShakePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(HerculesBeetleImpactShakePayload::new, HerculesBeetleImpactShakePayload::durationTicks);

    @Override
    public Type<HerculesBeetleImpactShakePayload> type() {
        return TYPE;
    }
}
