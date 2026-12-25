package com.modable.modfixes.mixin;

import com.modable.modfixes.Rules;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
public abstract class SlotLockMixin {
   @Inject(method = "canTakeItems", at = @At("HEAD"), cancellable = true)
   private void modfixes$mace(PlayerEntity player, CallbackInfoReturnable<Boolean> cir) {
      Slot slot = (Slot) (Object) this;
      if (player instanceof ServerPlayerEntity && slot instanceof CraftingResultSlot && !Rules.canTakeMace(player, slot.getStack())) {
         cir.setReturnValue(false);
      }
   }
}
