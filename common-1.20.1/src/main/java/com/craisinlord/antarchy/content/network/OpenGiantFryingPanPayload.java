package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record OpenGiantFryingPanPayload() implements CustomPacketPayload {
    public static final OpenGiantFryingPanPayload INSTANCE = new OpenGiantFryingPanPayload();
    public static final Type<OpenGiantFryingPanPayload> TYPE =
            new Type<>(Antarchy.id("open_giant_frying_pan"));
    public static final StreamCodec<ByteBuf, OpenGiantFryingPanPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<OpenGiantFryingPanPayload> type() {
        return TYPE;
    }
}
