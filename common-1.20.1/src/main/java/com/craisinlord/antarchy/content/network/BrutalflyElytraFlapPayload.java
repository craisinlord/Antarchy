package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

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
