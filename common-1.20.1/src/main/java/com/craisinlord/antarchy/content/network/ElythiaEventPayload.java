package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record ElythiaEventPayload(int event, long seed) implements CustomPacketPayload {
    public static final Type<ElythiaEventPayload> TYPE =
            new Type<>(Antarchy.id("elythia_event"));
    public static final StreamCodec<ByteBuf, ElythiaEventPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ElythiaEventPayload::event,
            ByteBufCodecs.VAR_LONG, ElythiaEventPayload::seed,
            ElythiaEventPayload::new
    );

    @Override
    public Type<ElythiaEventPayload> type() {
        return TYPE;
    }
}
