package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.ByteBufCodecs;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;

public record SpringyBootsLaunchPayload(int chargeTicks, boolean sprinting) implements CustomPacketPayload {
    public static final Type<SpringyBootsLaunchPayload> TYPE =
            new Type<>(Antarchy.id("springy_boots_launch"));
    public static final StreamCodec<ByteBuf, SpringyBootsLaunchPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, SpringyBootsLaunchPayload::chargeTicks,
                    ByteBufCodecs.BOOL, SpringyBootsLaunchPayload::sprinting,
                    SpringyBootsLaunchPayload::new
            );

    @Override
    public Type<SpringyBootsLaunchPayload> type() {
        return TYPE;
    }
}
