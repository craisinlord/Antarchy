package com.craisinlord.antarchy.content.network;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.anthology.network.CustomPacketPayload;
import com.craisinlord.anthology.network.StreamCodec;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record StatueBonePosePayload(int entityId, CompoundTag bones) implements CustomPacketPayload {
    public static final Type<StatueBonePosePayload> TYPE = new Type<>(new ResourceLocation(Antarchy.MODID, "statue_bone_pose"));
    public static final StreamCodec<ByteBuf, StatueBonePosePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                friendly.writeVarInt(payload.entityId());
                friendly.writeNbt(payload.bones());
            },
            buf -> {
                FriendlyByteBuf friendly = new FriendlyByteBuf(buf);
                int entityId = friendly.readVarInt();
                CompoundTag bones = friendly.readNbt();
                return new StatueBonePosePayload(entityId, bones == null ? new CompoundTag() : bones);
            }
    );

    @Override
    public Type<StatueBonePosePayload> type() {
        return TYPE;
    }
}
