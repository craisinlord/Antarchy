package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HerculesBeetleMountedChargePayload(boolean pressing, boolean cancelled) implements CustomPacketPayload {
    public static final Type<HerculesBeetleMountedChargePayload> TYPE =
            new Type<>(Antarchy.id("hercules_beetle_mounted_charge"));
    public static final StreamCodec<ByteBuf, HerculesBeetleMountedChargePayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, HerculesBeetleMountedChargePayload::pressing,
                    ByteBufCodecs.BOOL, HerculesBeetleMountedChargePayload::cancelled,
                    HerculesBeetleMountedChargePayload::new
            );

    @Override
    public Type<HerculesBeetleMountedChargePayload> type() {
        return TYPE;
    }
}
