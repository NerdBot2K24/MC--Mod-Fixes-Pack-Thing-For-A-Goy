package com.modable.modfixes;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;

public final class ModItems {
   public static Item TIER_1_TRADER, TIER_2_TRADER, DEATH_ANTIDOTE, REVIVE_BEACON, KILL_STREAK_FIXER;

   private static Item add(String name) {
      RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, ModFixes.id(name));
      return Registry.register(Registries.ITEM, key, new AbilityItem(new Item.Settings().registryKey(key).maxCount(16)));
   }

   public static void register() {
      TIER_1_TRADER = add("tier_1_trader");
      TIER_2_TRADER = add("tier_2_trader");
      DEATH_ANTIDOTE = add("death_antidote");
      REVIVE_BEACON = add("revive_beacon");
      KILL_STREAK_FIXER = add("kill_streak_fixer");
      ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(e -> {
         e.add(TIER_1_TRADER); e.add(TIER_2_TRADER); e.add(DEATH_ANTIDOTE); e.add(REVIVE_BEACON); e.add(KILL_STREAK_FIXER);
      });
   }
}
