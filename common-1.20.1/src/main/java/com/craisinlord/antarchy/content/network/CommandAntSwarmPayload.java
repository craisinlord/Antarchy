package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.StreamCodec;
import com.craisinlord.anthology.network.CustomPacketPayload;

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
