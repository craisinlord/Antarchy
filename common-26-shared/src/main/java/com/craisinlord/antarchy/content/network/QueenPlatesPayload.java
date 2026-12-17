package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record QueenPlatesPayload(int centerX, int centerZ, List<Long> marks) implements CustomPacketPayload {
    public static final Type<QueenPlatesPayload> TYPE = new Type<>(Antarchy.id("queen_plates"));
    public static final StreamCodec<ByteBuf, QueenPlatesPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QueenPlatesPayload::centerX,
            ByteBufCodecs.VAR_INT, QueenPlatesPayload::centerZ,
            ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list(4 * 256)), QueenPlatesPayload::marks,
            QueenPlatesPayload::new
    );

    @Override
    public Type<QueenPlatesPayload> type() {
        return TYPE;
    }
}
