package com.modable.modfixes;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.network.ServerPlayerEntity;

/** Tells each player's game how long is left on their cooldowns, for the bars at the top of the screen. */
public final class Cooldowns {
   public static final int DASH = 0, SLASH = 1, BASH = 2, BLAST = 3, GAPS = 4, SWAP = 5, WITHER = 6, COUNT = 7;

   public static void sync(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      int[] left = new int[COUNT];
      int max = d.tier >= 2 ? 2 : 1;
      // Dash uses charges, and only recharges while Dash is your ability
      if ("DASH".equals(d.ability) && d.dashCharges < max) left[DASH] = remaining(d.dashRechargeAt, now);
      left[SLASH] = remaining(d.cdSlash, now);
      left[BASH] = remaining(d.cdBash, now);
      left[BLAST] = remaining(d.cdBlast, now);
      // Gaps has no key ability: its one timer is the Tier 4 Resistance II
      if ("GAPS".equals(d.ability) && p.hasStatusEffect(StatusEffects.RESISTANCE)) left[GAPS] = remaining(d.resistDowngradeAt, now);
      left[SWAP] = remaining(d.cdSwap, now);
      left[WITHER] = remaining(d.cdWither, now);
      ServerPlayNetworking.send(p, new Payloads.CooldownPayload(left, Math.min(d.dashCharges, max), max));
   }

   private static int remaining(long until, long now) { return (int) Math.max(0, until - now); }
}
