package com.modable.modfixes;

import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;

/** Who caused an explosion, and the Explosion ability's damage rules. */
public final class Blasts {
   public static final RegistryKey<DamageType> TYPE = RegistryKey.of(RegistryKeys.DAMAGE_TYPE, ModFixes.id("blast"));
   /** Set only while a player's click is blowing up a bed or respawn anchor. */
   public static ServerPlayerEntity bedUser;

   public static ServerPlayerEntity clicker(DamageSource s) {
      return s.isOf(DamageTypes.BAD_RESPAWN_POINT) ? bedUser : null;
   }

   /** The player behind a TNT, crystal or bed explosion (never the ability). */
   public static ServerPlayerEntity causer(DamageSource s) {
      if (s.isOf(DamageTypes.PLAYER_EXPLOSION) && s.getAttacker() instanceof ServerPlayerEntity p) return p;
      return clicker(s);
   }
}
