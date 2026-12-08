package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BrutalflyElytraFlapPayload(int chargeTicks) implements CustomPacketPayload {
    public static final Type<BrutalflyElytraFlapPayload> TYPE =
            new Type<>(Antarchy.id("brutalfly_elytra_flap"));
    public static final StreamCodec<ByteBuf, BrutalflyElytraFlapPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(BrutalflyElytraFlapPayload::new, BrutalflyElytraFlapPayload::chargeTicks);

    @Override
    public Type<BrutalflyElytraFlapPayload> type() {
        return TYPE;
    }
}
