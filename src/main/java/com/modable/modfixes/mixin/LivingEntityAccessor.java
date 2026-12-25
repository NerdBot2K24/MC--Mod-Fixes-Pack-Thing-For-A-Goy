package com.modable.modfixes.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
   @Accessor("lastDamageTaken") float modfixes$getLastDamageTaken();
   @Accessor("lastDamageTaken") void modfixes$setLastDamageTaken(float value);
}
