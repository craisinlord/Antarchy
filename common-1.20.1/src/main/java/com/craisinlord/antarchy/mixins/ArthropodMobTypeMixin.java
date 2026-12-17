package com.craisinlord.antarchy.mixins;

import com.craisinlord.antarchy.Antarchy;
import com.craisinlord.antarchy.content.AntarchyTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ArthropodMobTypeMixin {
    @Inject(method = "getMobType", at = @At("RETURN"), cancellable = true)
    private void antarchy$countBugsAsArthropods(CallbackInfoReturnable<MobType> cir) {
        EntityType<?> type = ((LivingEntity) (Object) this).getType();
        if (cir.getReturnValue() == MobType.UNDEFINED && type.is(AntarchyTags.Entities.ARTHROPOD)
                && BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Antarchy.MODID)) {
            cir.setReturnValue(MobType.ARTHROPOD);
        }
    }
}
