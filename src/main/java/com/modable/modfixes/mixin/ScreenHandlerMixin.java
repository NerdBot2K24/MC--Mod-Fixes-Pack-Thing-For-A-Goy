package com.modable.modfixes.mixin;

import com.modable.modfixes.Rules;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerMixin {
   /** Shift-clicking hands the crafting hooks an empty stack, so limited items must be clicked normally. */
   @Inject(method = "onSlotClick", at = @At("HEAD"), cancellable = true)
   private void modfixes$noShift(int index, int button, SlotActionType action, PlayerEntity player, CallbackInfo ci) {
      ScreenHandler self = (ScreenHandler) (Object) this;
      if (player instanceof ServerPlayerEntity && action == SlotActionType.QUICK_MOVE && index >= 0 && index < self.slots.size()
            && Rules.isLimited(self, self.getSlot(index))) {
         player.sendMessage(Text.literal("Limited item: click it instead of shift-clicking."), true);
         ci.cancel();
      }
   }
}
