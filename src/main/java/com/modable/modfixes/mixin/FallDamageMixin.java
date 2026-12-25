package com.modable.modfixes.mixin;

import com.modable.modfixes.ModState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class FallDamageMixin {
   @Inject(method = "handleFallDamage", at = @At("HEAD"), cancellable = true)
   private void modfixes$negate(double fallDistance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
      if ((Object) this instanceof ServerPlayerEntity p) {
         ModState.PlayerData d = ModState.getIfPresent(p);
         if (d != null && "DASH".equals(d.ability) && d.dashNegate) {
            d.dashNegate = false;
            cir.setReturnValue(false);
         }
      }
   }

   @ModifyVariable(method = "handleFallDamage", at = @At("HEAD"), argsOnly = true)
   private float modfixes$half(float multiplier) {
      if ((Object) this instanceof ServerPlayerEntity p) {
         ModState.PlayerData d = ModState.getIfPresent(p);
         if (d != null && "DASH".equals(d.ability)) return multiplier * 0.5F;
      }
      return multiplier;
   }
}
