package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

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
