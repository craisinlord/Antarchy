package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record QueenCagesPayload(List<Integer> cages) implements CustomPacketPayload {
    public static final Type<QueenCagesPayload> TYPE = new Type<>(Antarchy.id("queen_cages"));
    public static final StreamCodec<ByteBuf, QueenCagesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.cages().size());
                for (int value : payload.cages()) {
                    friendly.writeVarInt(value);
                }
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int size = Math.min(friendly.readVarInt(), 3 * 32);
                List<Integer> cages = new ArrayList<>(size);
                for (int index = 0; index < size; index++) {
                    cages.add(friendly.readVarInt());
                }
                return new QueenCagesPayload(cages);
            }
    );

    @Override
    public Type<QueenCagesPayload> type() {
        return TYPE;
    }
}
