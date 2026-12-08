package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record HerculesBeetleMountedAttackPayload() implements CustomPacketPayload {
    public static final Type<HerculesBeetleMountedAttackPayload> TYPE =
            new Type<>(Antarchy.id("hercules_beetle_mounted_attack"));
    public static final StreamCodec<ByteBuf, HerculesBeetleMountedAttackPayload> STREAM_CODEC =
            StreamCodec.unit(new HerculesBeetleMountedAttackPayload());

    @Override
    public Type<HerculesBeetleMountedAttackPayload> type() {
        return TYPE;
    }
}
