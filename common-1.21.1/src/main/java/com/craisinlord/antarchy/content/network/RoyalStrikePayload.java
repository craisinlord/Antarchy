package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

public record RoyalStrikePayload(int kind, List<Vec3> points) implements CustomPacketPayload {
    public static final int MOST_POINTS = 72;
    public static final Type<RoyalStrikePayload> TYPE = new Type<>(Antarchy.id("royal_strike"));
    private static final StreamCodec<ByteBuf, Vec3> POINT = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, Vec3::x,
            ByteBufCodecs.DOUBLE, Vec3::y,
            ByteBufCodecs.DOUBLE, Vec3::z,
            Vec3::new);
    public static final StreamCodec<ByteBuf, RoyalStrikePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RoyalStrikePayload::kind,
            POINT.apply(ByteBufCodecs.list(MOST_POINTS)), RoyalStrikePayload::points,
            RoyalStrikePayload::new);

    @Override
    public Type<RoyalStrikePayload> type() {
        return TYPE;
    }
}
