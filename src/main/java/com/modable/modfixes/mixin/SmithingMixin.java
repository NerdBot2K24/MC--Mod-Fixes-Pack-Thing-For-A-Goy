package com.modable.modfixes.mixin;

import com.modable.modfixes.Rules;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SmithingScreenHandler.class)
public abstract class SmithingMixin {
   @Inject(method = "canTakeOutput", at = @At("HEAD"), cancellable = true)
   private void modfixes$lock(PlayerEntity player, boolean present, CallbackInfoReturnable<Boolean> cir) {
      ScreenHandler self = (ScreenHandler) (Object) this;
      ItemStack result = self.getSlot(3).getStack();
      if (player instanceof ServerPlayerEntity && Rules.isUpgrade(self, result) && !Rules.canSmith(player, result)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(method = "onTakeOutput", at = @At("HEAD"))
   private void modfixes$record(PlayerEntity player, ItemStack stack, CallbackInfo ci) {
      if (player instanceof ServerPlayerEntity && Rules.isUpgrade((ScreenHandler) (Object) this, stack)) Rules.onSmithed(player, stack);
   }
}
