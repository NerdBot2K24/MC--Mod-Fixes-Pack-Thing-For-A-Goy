package com.modable.modfixes.mixin;

import com.modable.modfixes.Blasts;
import com.modable.modfixes.ModState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class DamageMixin {
   @ModifyVariable(method = "damage", at = @At("HEAD"), argsOnly = true)
   private float modfixes$scale(float amount, ServerWorld world, DamageSource source) {
      Object self = this;
      ServerPlayerEntity causer = Blasts.causer(source);
      if (causer != null && causer != self) {
         ModState.PlayerData c = ModState.getIfPresent(causer);
         if (c != null && "EXPLOSION".equals(c.ability) && c.tier >= 2) amount *= 1.35F;
      }
      if (self instanceof ServerPlayerEntity p) {
         ModState.PlayerData d = ModState.getIfPresent(p);
         if (d != null) {
            if (d.deathStreak >= 5) amount *= 1.1F;
            if (d.deathStreak >= 8) amount *= 1.25F;
            if ("EXPLOSION".equals(d.ability) && source.isIn(DamageTypeTags.IS_EXPLOSION)) amount *= 0.75F;
         }
      }
      return amount;
   }
}
