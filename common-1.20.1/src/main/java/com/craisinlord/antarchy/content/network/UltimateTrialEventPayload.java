package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record UltimateTrialEventPayload(int event, BlockPos pos, int data) implements CustomPacketPayload {
    public static final Type<UltimateTrialEventPayload> TYPE =
            new Type<>(new ResourceLocation(Antarchy.MODID, "ultimate_trial_event"));
    public static final StreamCodec<ByteBuf, UltimateTrialEventPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.event());
                friendly.writeBlockPos(payload.pos());
                friendly.writeVarInt(payload.data());
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int event = friendly.readVarInt();
                BlockPos pos = friendly.readBlockPos();
                int data = friendly.readVarInt();
                return new UltimateTrialEventPayload(event, pos, data);
            }
    );

    @Override
    public Type<UltimateTrialEventPayload> type() {
        return TYPE;
    }
}
