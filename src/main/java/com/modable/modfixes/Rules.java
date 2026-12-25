package com.modable.modfixes;

import net.minecraft.server.MinecraftServer;
import com.modable.modfixes.mixin.LivingEntityAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.slot.CraftingResultSlot;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Unit;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class Rules {
   private static boolean inPressure;

   public static void bumpTier(ModState.PlayerData d) {
      d.tierKills = Math.max(d.tierKills, (d.tier - 1) * 5) + 1;
      d.tier = Math.min(4, 1 + d.tierKills / 5);
   }

   public static boolean isNetheriteArmor(ItemStack s) {
      return s.isOf(Items.NETHERITE_HELMET) || s.isOf(Items.NETHERITE_CHESTPLATE)
            || s.isOf(Items.NETHERITE_LEGGINGS) || s.isOf(Items.NETHERITE_BOOTS);
   }

   /** A diamond-to-netherite upgrade. Trimming existing netherite armor does not count. */
   public static boolean isUpgrade(ScreenHandler handler, ItemStack result) {
      return isNetheriteArmor(result) && !isNetheriteArmor(handler.getSlot(1).getStack());
   }

   public static boolean isLimited(ScreenHandler handler, Slot slot) {
      if (slot instanceof CraftingResultSlot) return slot.getStack().isOf(Items.MACE);
      return handler instanceof SmithingScreenHandler && slot.id == 3 && isUpgrade(handler, slot.getStack());
   }

   private static String key(PlayerEntity p, ItemStack s) { return p.getUuidAsString() + ":" + Registries.ITEM.getId(s.getItem()); }

   public static boolean canTakeMace(PlayerEntity p, ItemStack s) {
      if (!s.isOf(Items.MACE) || ModState.macesCrafted < 3) return true;
      p.sendMessage(Text.literal("Only 3 maces can ever be crafted on this server."), true);
      return false;
   }

   public static boolean canSmith(PlayerEntity p, ItemStack result) {
      String why = null;
      if (ModState.eggOwner == null) why = "Netherite armor is locked until someone picks up the dragon egg.";
      else if (!ModState.eggOwner.equals(p.getUuidAsString())) why = "Only the dragon egg holder can craft netherite armor.";
      else if (ModState.netheriteCrafted.contains(key(p, result))) why = "You may only craft one full set of netherite armor.";
      if (why == null) return true;
      p.sendMessage(Text.literal(why), true);
      return false;
   }

   public static void onMaceCrafted(PlayerEntity p, ItemStack s) {
      if (!s.isOf(Items.MACE)) return;
      ModState.macesCrafted++;
      ModState.save();
      p.sendMessage(Text.literal("Maces crafted: " + ModState.macesCrafted + "/3"), true);
   }

   public static void onSmithed(PlayerEntity p, ItemStack s) {
      ModState.netheriteCrafted.add(key(p, s));
      ModState.save();
   }

   public static void scanForEgg(ServerPlayerEntity p) {
      if (ModState.eggOwner != null) return;
      for (int i = 0; i < p.getInventory().size(); i++) {
         if (!p.getInventory().getStack(i).isOf(Items.DRAGON_EGG)) continue;
         ModState.eggOwner = p.getUuidAsString();
         p.getServerWorld().getServer().getPlayerManager().broadcast(
               Text.literal(p.getName().getString() + " picked up the dragon egg and may now craft one full netherite armor set."), false);
         ModState.save();
         return;
      }
   }

   public static void protectNetherite(ServerPlayerEntity p) {
      if (!p.getUuidAsString().equals(ModState.eggOwner)) return;
      for (int i = 0; i < p.getInventory().size(); i++) {
         ItemStack s = p.getInventory().getStack(i);
         if (s.isOf(Items.DRAGON_EGG) || isNetheriteArmor(s)) s.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
      }
   }

   /** Armor Tier 3: +85 durability on worn pieces only; taken back when it no longer applies. */
   public static void armorDurability(ServerPlayerEntity p, ModState.PlayerData d) {
      boolean active = "ARMOR".equals(d.ability) && d.tier >= 3;
      List<ItemStack> worn = new ArrayList<>();
      for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
         worn.add(p.getEquippedStack(slot));
      }
      if (active) for (ItemStack s : worn) {
         int base = s.getItem().getDefaultStack().getMaxDamage();
         if (base > 0 && s.getMaxDamage() == base) s.set(DataComponentTypes.MAX_DAMAGE, base + 85);
      }
      for (int i = 0; i < p.getInventory().size(); i++) {
         ItemStack s = p.getInventory().getStack(i);
         int base = s.getItem().getDefaultStack().getMaxDamage();
         if (base <= 0 || s.getMaxDamage() != base + 85 || (active && worn.contains(s))) continue;
         s.setDamage(Math.min(s.getDamage(), base - 1));
         s.set(DataComponentTypes.MAX_DAMAGE, base);
      }
   }

   /** Rescues the egg and netherite armor that fall into the void, in any dimension. */
   public static void voidGuard(MinecraftServer server) {
      for (ServerWorld world : server.getWorlds()) {
         for (Entity e : world.iterateEntities()) {
            if (!(e instanceof ItemEntity item) || item.getY() >= world.getBottomY()) continue;
            ItemStack s = item.getStack();
            if (!s.isOf(Items.DRAGON_EGG) && !isNetheriteArmor(s)) continue;
            item.setVelocity(Vec3d.ZERO);
            if (world.getRegistryKey() == World.END) item.requestTeleport(100.5, 52, 0.5); // End platform
            else {
               world.getChunk(0, 0);
               item.requestTeleport(0.5, Math.max(world.getTopY(Heightmap.Type.MOTION_BLOCKING, 0, 0), 70) + 1, 0.5);
            }
         }
      }
   }

   /** Pressure: +1 armor-ignoring damage per melee hit, without weakening invulnerability frames. */
   public static void pressure(LivingEntity victim, DamageSource source, float taken) {
      if (inPressure || taken <= 0 || !(source.getAttacker() instanceof ServerPlayerEntity a) || a == victim
            || source.getSource() != a || !victim.isAlive()) return;
      ModState.PlayerData d = ModState.getIfPresent(a);
      if (d == null || !"PRESSURE".equals(d.ability)) return;
      int regen = victim.timeUntilRegen;
      float last = ((LivingEntityAccessor) victim).modfixes$getLastDamageTaken();
      inPressure = true;
      try {
         victim.timeUntilRegen = 0;
         victim.damage(a.getServerWorld(), a.getDamageSources().indirectMagic(a, a), 1F);
      } finally {
         victim.timeUntilRegen = regen;
         ((LivingEntityAccessor) victim).modfixes$setLastDamageTaken(last);
         inPressure = false;
      }
   }
}
