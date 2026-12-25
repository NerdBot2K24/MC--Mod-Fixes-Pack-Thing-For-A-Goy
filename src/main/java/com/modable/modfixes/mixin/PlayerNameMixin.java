package com.modable.modfixes.mixin;

import com.modable.modfixes.ModState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerNameMixin {
   @Inject(method = "getDisplayName", at = @At("HEAD"), cancellable = true)
   private void modfixes$scramble(CallbackInfoReturnable<Text> cir) {
      if ((Object) this instanceof ServerPlayerEntity p) {
         ModState.PlayerData d = ModState.getIfPresent(p);
         if (d != null && (d.invisibleKill || p.isInvisible())) cir.setReturnValue(Text.literal("xxxxxxxx").formatted(Formatting.OBFUSCATED));
      }
   }
}
