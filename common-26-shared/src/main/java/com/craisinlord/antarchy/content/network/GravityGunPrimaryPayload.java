package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record GravityGunPrimaryPayload() implements CustomPacketPayload {
    public static final Type<GravityGunPrimaryPayload> TYPE = new Type<>(Antarchy.id("gravity_gun_primary"));
    public static final StreamCodec<ByteBuf, GravityGunPrimaryPayload> STREAM_CODEC = StreamCodec.unit(new GravityGunPrimaryPayload());

    @Override
    public Type<GravityGunPrimaryPayload> type() {
        return TYPE;
    }
}
