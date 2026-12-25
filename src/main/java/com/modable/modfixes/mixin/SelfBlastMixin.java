package com.modable.modfixes.mixin;

import com.modable.modfixes.Blasts;
import com.modable.modfixes.ModState;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerEntity.class)
public abstract class SelfBlastMixin {
   /** Explosion Tier 4: your own TNT and bed blasts heal you instead of hurting. Runs before any damage scaling. */
   @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
   private void modfixes$heal(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
      ServerPlayerEntity p = (ServerPlayerEntity) (Object) this;
      if (Blasts.causer(source) != p || !p.isAlive()) return;
      ModState.PlayerData d = ModState.getIfPresent(p);
      if (d == null || !"EXPLOSION".equals(d.ability) || d.tier < 4) return;
      p.heal(amount * 0.375F); // half of what would have landed after the 25% reduction
      cir.setReturnValue(false);
   }
}
