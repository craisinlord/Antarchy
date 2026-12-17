package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record QueenCagesPayload(List<Integer> cages) implements CustomPacketPayload {
    public static final Type<QueenCagesPayload> TYPE = new Type<>(Antarchy.id("queen_cages"));
    public static final StreamCodec<ByteBuf, QueenCagesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(3 * 32)), QueenCagesPayload::cages,
            QueenCagesPayload::new
    );

    @Override
    public Type<QueenCagesPayload> type() {
        return TYPE;
    }
}
