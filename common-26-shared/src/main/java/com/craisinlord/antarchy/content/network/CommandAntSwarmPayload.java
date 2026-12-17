package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CommandAntSwarmPayload(boolean rideWave) implements CustomPacketPayload {
    public static final Type<CommandAntSwarmPayload> TYPE = new Type<>(Antarchy.id("command_ant_swarm"));
    public static final StreamCodec<ByteBuf, CommandAntSwarmPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CommandAntSwarmPayload::rideWave,
            CommandAntSwarmPayload::new
    );

    @Override
    public Type<CommandAntSwarmPayload> type() {
        return TYPE;
    }
}
