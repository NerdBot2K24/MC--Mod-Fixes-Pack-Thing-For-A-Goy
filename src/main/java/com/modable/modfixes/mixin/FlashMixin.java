package com.modable.modfixes.mixin;

import com.modable.modfixes.client.ChargeFlash;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class FlashMixin {
   @Inject(method = "getAnimationCounter", at = @At("HEAD"), cancellable = true)
   private void modfixes$flash(LivingEntityRenderState state, CallbackInfoReturnable<Float> cir) {
      if (state instanceof PlayerEntityRenderState player && ChargeFlash.isWhite(player.id)) cir.setReturnValue(1.0F);
   }
}
