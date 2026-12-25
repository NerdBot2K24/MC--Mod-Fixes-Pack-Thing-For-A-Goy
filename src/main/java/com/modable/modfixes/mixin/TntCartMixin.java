package com.modable.modfixes.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.vehicle.TntMinecartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class TntCartMixin {
   /** One TNT minecart takes at most 6 hearts, measured after armor, protection and every damage boost. */
   @Inject(method = "modifyAppliedDamage", at = @At("RETURN"), cancellable = true)
   private void modfixes$capCart(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
      if (source.getSource() instanceof TntMinecartEntity && cir.getReturnValueF() > 12F) cir.setReturnValue(12F);
   }
}
