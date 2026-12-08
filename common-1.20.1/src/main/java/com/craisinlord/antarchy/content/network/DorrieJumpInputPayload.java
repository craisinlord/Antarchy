package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record DorrieJumpInputPayload(boolean pressing) implements CustomPacketPayload {
    public static final Type<DorrieJumpInputPayload> TYPE =
            new Type<>(Antarchy.id("dorrie_jump_input"));
    public static final StreamCodec<ByteBuf, DorrieJumpInputPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, DorrieJumpInputPayload::pressing,
                    DorrieJumpInputPayload::new
            );

    @Override
    public Type<DorrieJumpInputPayload> type() {
        return TYPE;
    }
}
