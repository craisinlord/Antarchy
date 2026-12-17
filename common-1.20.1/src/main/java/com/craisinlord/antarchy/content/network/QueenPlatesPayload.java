package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record QueenPlatesPayload(int centerX, int centerZ, List<Long> marks) implements CustomPacketPayload {
    public static final Type<QueenPlatesPayload> TYPE = new Type<>(Antarchy.id("queen_plates"));
    public static final StreamCodec<ByteBuf, QueenPlatesPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.centerX());
                friendly.writeVarInt(payload.centerZ());
                friendly.writeVarInt(payload.marks().size());
                for (long value : payload.marks()) {
                    friendly.writeVarLong(value);
                }
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int centerX = friendly.readVarInt();
                int centerZ = friendly.readVarInt();
                int size = Math.min(friendly.readVarInt(), 4 * 256);
                List<Long> marks = new ArrayList<>(size);
                for (int index = 0; index < size; index++) {
                    marks.add(friendly.readVarLong());
                }
                return new QueenPlatesPayload(centerX, centerZ, marks);
            }
    );

    @Override
    public Type<QueenPlatesPayload> type() {
        return TYPE;
    }
}
