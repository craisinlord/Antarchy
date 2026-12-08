package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BigBerthaModeCyclePayload() implements CustomPacketPayload {
    public static final Type<BigBerthaModeCyclePayload> TYPE = new Type<>(Antarchy.id("big_bertha_mode_cycle"));
    public static final StreamCodec<ByteBuf, BigBerthaModeCyclePayload> STREAM_CODEC = StreamCodec.unit(new BigBerthaModeCyclePayload());

    @Override
    public Type<BigBerthaModeCyclePayload> type() {
        return TYPE;
    }
}
