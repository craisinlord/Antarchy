package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record CommandAntSwarmPayload() implements CustomPacketPayload {
    public static final Type<CommandAntSwarmPayload> TYPE = new Type<>(Antarchy.id("command_ant_swarm"));
    public static final StreamCodec<ByteBuf, CommandAntSwarmPayload> STREAM_CODEC = StreamCodec.unit(new CommandAntSwarmPayload());

    @Override
    public Type<CommandAntSwarmPayload> type() {
        return TYPE;
    }
}
