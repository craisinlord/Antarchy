package com.craisinlord.antarchy.content.client.vfx;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record VfxOptions(
        ParticleType<VfxOptions> type,
        String effect,
        float yaw,
        float pitch,
        float scale,
        boolean sticky,
        int key,
        int mode,
        float reach
) implements ParticleOptions {
    public static final int SPAWN = 0;
    public static final int MOVE = 1;
    public static final int STOP = 2;
    public static final int FADE = 3;

    public VfxOptions(ParticleType<VfxOptions> type, String effect, float yaw, float pitch, float scale, boolean sticky, int key, int mode) {
        this(type, effect, yaw, pitch, scale, sticky, key, mode, 0.0F);
    }

    public static MapCodec<VfxOptions> codec(ParticleType<VfxOptions> type) {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.fieldOf("effect").forGetter(VfxOptions::effect),
                Codec.FLOAT.optionalFieldOf("yaw", 0.0F).forGetter(VfxOptions::yaw),
                Codec.FLOAT.optionalFieldOf("pitch", 0.0F).forGetter(VfxOptions::pitch),
                Codec.FLOAT.optionalFieldOf("scale", 1.0F).forGetter(VfxOptions::scale),
                Codec.BOOL.optionalFieldOf("sticky", false).forGetter(VfxOptions::sticky),
                Codec.INT.optionalFieldOf("key", 0).forGetter(VfxOptions::key),
                Codec.INT.optionalFieldOf("mode", SPAWN).forGetter(VfxOptions::mode),
                Codec.FLOAT.optionalFieldOf("reach", 0.0F).forGetter(VfxOptions::reach)
        ).apply(instance, (effect, yaw, pitch, scale, sticky, key, mode, reach) ->
                new VfxOptions(type, effect, yaw, pitch, scale, sticky, key, mode, reach)));
    }

    public static StreamCodec<? super ByteBuf, VfxOptions> streamCodec(ParticleType<VfxOptions> type) {
        return new StreamCodec<>() {
            @Override
            public VfxOptions decode(ByteBuf buffer) {
                return new VfxOptions(type, ByteBufCodecs.STRING_UTF8.decode(buffer), buffer.readFloat(), buffer.readFloat(),
                        buffer.readFloat(), buffer.readBoolean(), ByteBufCodecs.VAR_INT.decode(buffer), buffer.readByte(), buffer.readFloat());
            }

            @Override
            public void encode(ByteBuf buffer, VfxOptions value) {
                ByteBufCodecs.STRING_UTF8.encode(buffer, value.effect());
                buffer.writeFloat(value.yaw());
                buffer.writeFloat(value.pitch());
                buffer.writeFloat(value.scale());
                buffer.writeBoolean(value.sticky());
                ByteBufCodecs.VAR_INT.encode(buffer, value.key());
                buffer.writeByte(value.mode());
                buffer.writeFloat(value.reach());
            }
        };
    }

    @Override
    public ParticleType<?> getType() {
        return this.type;
    }
}
