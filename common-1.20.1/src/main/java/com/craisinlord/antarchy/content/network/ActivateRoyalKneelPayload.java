package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record ActivateRoyalKneelPayload() implements CustomPacketPayload {
    public static final Type<ActivateRoyalKneelPayload> TYPE = new Type<>(
            Antarchy.id("activate_royal_kneel"));
    public static final StreamCodec<ByteBuf, ActivateRoyalKneelPayload> STREAM_CODEC = StreamCodec.unit(new ActivateRoyalKneelPayload());

    @Override
    public Type<ActivateRoyalKneelPayload> type() {
        return TYPE;
    }
}
