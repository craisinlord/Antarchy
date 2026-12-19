package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

public record RoyalStrikePayload(int kind, List<Vec3> points) implements CustomPacketPayload {
    public static final int MOST_POINTS = 72;
    public static final Type<RoyalStrikePayload> TYPE = new Type<>(Antarchy.id("royal_strike"));
    public static final StreamCodec<ByteBuf, RoyalStrikePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.kind());
                friendly.writeVarInt(payload.points().size());
                for (Vec3 point : payload.points()) {
                    friendly.writeDouble(point.x);
                    friendly.writeDouble(point.y);
                    friendly.writeDouble(point.z);
                }
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int kind = friendly.readVarInt();
                int size = Math.min(friendly.readVarInt(), MOST_POINTS);
                List<Vec3> points = new ArrayList<>(size);
                for (int index = 0; index < size; index++) {
                    points.add(new Vec3(friendly.readDouble(), friendly.readDouble(), friendly.readDouble()));
                }
                return new RoyalStrikePayload(kind, points);
            }
    );

    @Override
    public Type<RoyalStrikePayload> type() {
        return TYPE;
    }
}
