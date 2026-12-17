package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.gravity.GravityApi;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.world.entity.player.Player;

public record DriftPayload(float x, float z) implements CustomPacketPayload {
    public static final Type<DriftPayload> TYPE = new Type<>(Antarchy.id("drift"));
    public static final StreamCodec<ByteBuf, DriftPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, DriftPayload::x,
            ByteBufCodecs.FLOAT, DriftPayload::z,
            DriftPayload::new);

    public void apply(Player player) {
        GravityApi.setWorldVelocity(player, GravityApi.getWorldVelocity(player).add(this.x, 0.0D, this.z));
    }

    @Override
    public Type<DriftPayload> type() {
        return TYPE;
    }
}
