package com.craisinlord.antarchy.content.client.vfx;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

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

    public static ParticleOptions.Deserializer<VfxOptions> deserializer() {
        return new ParticleOptions.Deserializer<>() {
            @Override
            public VfxOptions fromCommand(ParticleType<VfxOptions> type, StringReader reader) throws CommandSyntaxException {
                reader.expect(' ');
                String effect = reader.readString();
                reader.expect(' ');
                float yaw = reader.readFloat();
                reader.expect(' ');
                float pitch = reader.readFloat();
                reader.expect(' ');
                float scale = reader.readFloat();
                reader.expect(' ');
                boolean sticky = reader.readBoolean();
                reader.expect(' ');
                int key = reader.readInt();
                reader.expect(' ');
                int mode = reader.readInt();
                reader.expect(' ');
                float reach = reader.readFloat();
                return new VfxOptions(type, effect, yaw, pitch, scale, sticky, key, mode, reach);
            }

            @Override
            public VfxOptions fromNetwork(ParticleType<VfxOptions> type, FriendlyByteBuf buffer) {
                return new VfxOptions(type, buffer.readUtf(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat(),
                        buffer.readBoolean(), buffer.readVarInt(), buffer.readByte(), buffer.readFloat());
            }
        };
    }

    @Override
    public void writeToNetwork(FriendlyByteBuf buffer) {
        buffer.writeUtf(this.effect);
        buffer.writeFloat(this.yaw);
        buffer.writeFloat(this.pitch);
        buffer.writeFloat(this.scale);
        buffer.writeBoolean(this.sticky);
        buffer.writeVarInt(this.key);
        buffer.writeByte(this.mode);
        buffer.writeFloat(this.reach);
    }

    @Override
    public String writeToString() {
        return String.format(Locale.ROOT, "%s %s %f %f %f %s %d %d %f",
                BuiltInRegistries.PARTICLE_TYPE.getKey(this.type), this.effect, this.yaw, this.pitch, this.scale,
                this.sticky, this.key, this.mode, this.reach);
    }

    @Override
    public ParticleType<?> getType() {
        return this.type;
    }
}
