package com.craisinlord.antarchy.forge.mixins.infinity;

import com.craisinlord.antarchy.Antarchy;
import net.lerariemann.infinity.util.config.ConfigGenInvocation;
import net.lerariemann.infinity.util.config.ConfigGenerator;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ConfigGenInvocation.class, remap = false)
public class ConfigGenInvocationMixin {

    @Redirect(
            method = "run",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/lerariemann/infinity/util/config/ConfigGenerator;generateAll(Lnet/minecraft/server/MinecraftServer;)V"
            ),
            remap = false
    )
    private void antarchy$safeGenerateAll(MinecraftServer server) {
        try {
            ConfigGenerator.generateAll(server);
        } catch (Exception | LinkageError e) {
            Antarchy.LOGGER.error(
                    "[Antarchy] Infinite Dimensions config generation crashed, likely because of a mod with a malformed surface rule or a mismatched dependency. Player login will continue.",
                    e
            );
        }
    }
}
