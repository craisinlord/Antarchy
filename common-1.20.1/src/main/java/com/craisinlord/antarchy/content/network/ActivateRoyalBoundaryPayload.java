package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record ActivateRoyalBoundaryPayload() implements CustomPacketPayload {
    public static final Type<ActivateRoyalBoundaryPayload> TYPE = new Type<>(
            Antarchy.id("activate_royal_boundary"));
    public static final StreamCodec<ByteBuf, ActivateRoyalBoundaryPayload> STREAM_CODEC = StreamCodec.unit(new ActivateRoyalBoundaryPayload());

    @Override
    public Type<ActivateRoyalBoundaryPayload> type() {
        return TYPE;
    }
}
