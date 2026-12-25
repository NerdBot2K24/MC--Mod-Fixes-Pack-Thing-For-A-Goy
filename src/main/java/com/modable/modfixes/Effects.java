package com.modable.modfixes;

import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Re-checks every streak buff and debuff, so respawn, milk, totems and relogging cannot break them. */
public final class Effects {
   private static final int[][] HEARTS = {{14, 10}, {11, 8}, {10, 6}, {8, 4}, {4, 2}, {1, 1}};

   public static void sync(ServerPlayerEntity p, ModState.PlayerData d) {
      int ks = d.killStreak, ds = d.deathStreak;
      effect(p, StatusEffects.SPEED, ks >= 2);
      effect(p, StatusEffects.LUCK, ks >= 3);
      effect(p, StatusEffects.STRENGTH, ks >= 5);
      effect(p, StatusEffects.HASTE, ks >= 7);
      effect(p, StatusEffects.HEALTH_BOOST, false); // left over from the old version
      effect(p, StatusEffects.SLOWNESS, ds >= 2);
      effect(p, StatusEffects.WEAKNESS, ds >= 4);
      effect(p, StatusEffects.SLOW_FALLING, ds >= 7);
      int hearts = 0;
      for (int[] row : HEARTS) if (ks >= row[0]) { hearts = row[1]; break; }
      modifier(p, EntityAttributes.MAX_HEALTH, "kill_hearts", hearts * 2.0);
      modifier(p, EntityAttributes.EXPLOSION_KNOCKBACK_RESISTANCE, "blast_resist", "EXPLOSION".equals(d.ability) ? 0.15 : 0);
      if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
   }

   /** Only ever removes infinite effects, so potions and beacons are left alone. */
   private static void effect(ServerPlayerEntity p, RegistryEntry<StatusEffect> type, boolean wanted) {
      StatusEffectInstance now = p.getStatusEffect(type);
      if (!wanted) {
         if (now != null && now.isInfinite()) p.removeStatusEffect(type);
      } else if (now == null || (!now.isInfinite() && now.getAmplifier() == 0)) {
         p.addStatusEffect(new StatusEffectInstance(type, -1, 0, false, false, true));
      }
   }

   private static void modifier(ServerPlayerEntity p, RegistryEntry<EntityAttribute> attribute, String name, double value) {
      EntityAttributeInstance inst = p.getAttributeInstance(attribute);
      if (inst == null) return;
      Identifier id = ModFixes.id(name);
      EntityAttributeModifier old = inst.getModifier(id);
      if (old != null && old.value() == value) return;
      if (old != null) inst.removeModifier(id);
      if (value != 0) inst.addPersistentModifier(new EntityAttributeModifier(id, value, EntityAttributeModifier.Operation.ADD_VALUE));
   }
}
