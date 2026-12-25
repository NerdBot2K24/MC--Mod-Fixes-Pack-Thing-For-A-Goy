package com.modable.modfixes.mixin;

import com.modable.modfixes.AbilityHandler;
import com.modable.modfixes.ModState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnderPearlItem.class)
public abstract class EnderPearlMixin {
   @Inject(method = "use", at = @At("HEAD"), cancellable = true)
   private void modfixes$cooldown(World world, PlayerEntity user, Hand hand, CallbackInfoReturnable<ActionResult> cir) {
      if (!(user instanceof ServerPlayerEntity p)) return;
      ModState.PlayerData d = ModState.get(p);
      long now = System.currentTimeMillis();
      if (now < d.nextPearlAt) {
         AbilityHandler.bar(p, "Ender pearl cooldown: " + (d.nextPearlAt - now + 999) / 1000 + "s");
         p.playerScreenHandler.syncState();
         cir.setReturnValue(ActionResult.FAIL);
      } else d.nextPearlAt = now + 10000L;
   }
}
