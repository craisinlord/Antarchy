package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BloodglassStatePayload(int shieldsActive, int shieldsMax) implements CustomPacketPayload {
    public static final Type<BloodglassStatePayload> TYPE =
            new Type<>(Antarchy.id("bloodglass_state"));
    public static final StreamCodec<ByteBuf, BloodglassStatePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BloodglassStatePayload::shieldsActive,
            ByteBufCodecs.VAR_INT, BloodglassStatePayload::shieldsMax,
            BloodglassStatePayload::new
    );

    @Override
    public Type<BloodglassStatePayload> type() {
        return TYPE;
    }
}
