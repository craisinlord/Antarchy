package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record StatueBonePosePayload(int entityId, CompoundTag bones) implements CustomPacketPayload {
    public static final Type<StatueBonePosePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Antarchy.MODID, "statue_bone_pose"));
    public static final StreamCodec<ByteBuf, StatueBonePosePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT,
            StatueBonePosePayload::entityId,
            ByteBufCodecs.COMPOUND_TAG,
            StatueBonePosePayload::bones,
            StatueBonePosePayload::new
    );

    @Override
    public Type<StatueBonePosePayload> type() {
        return TYPE;
    }
}
