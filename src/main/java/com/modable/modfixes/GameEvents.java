package com.modable.modfixes;

import net.minecraft.server.BannedPlayerEntry;
import net.minecraft.server.PlayerConfigEntry;
import java.util.Date;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.LeavesBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

public final class GameEvents {
   private static final Map<UUID, Vec3d> LAST_POS = new HashMap<>();
   private static final Map<UUID, Vec3d> MOTION = new HashMap<>();

   public static Vec3d motion(ServerPlayerEntity p) { return MOTION.getOrDefault(p.getUuid(), Vec3d.ZERO); }

   public static void register() {
      ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onJoin(handler.player));
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
         AbilityHandler.cancelCharge(handler.player, ModState.get(handler.player));
         LAST_POS.remove(handler.player.getUuid());
      });
      ServerPlayerEvents.AFTER_RESPAWN.register((oldP, newP, alive) -> onRespawn(newP));
      ServerLivingEntityEvents.AFTER_DEATH.register(GameEvents::onDeath);
      ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
         Rules.pressure(entity, source, taken);
         if (taken > 0 && source.getAttacker() instanceof ServerPlayerEntity a && a != entity && entity.isAlive()) {
            ModState.PlayerData d = ModState.getIfPresent(a);
            if (d != null && d.deathStreak >= 12) entity.heal(taken * 0.25F);
         }
      });
      PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
         if (player instanceof ServerPlayerEntity p && !p.isCreative() && "GAPS".equals(ModState.get(p).ability)
               && state.getBlock() instanceof LeavesBlock && !state.get(LeavesBlock.PERSISTENT)
               && world.getRandom().nextFloat() < 0.005F) {
            Block.dropStack(world, pos, new ItemStack(Items.GOLDEN_APPLE, 2));
         }
      });
      AttackEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
         if (player instanceof ServerPlayerEntity p && target instanceof LivingEntity && p.fallDistance > 0 && !p.isOnGround()
               && !p.isClimbing() && !p.isTouchingWater()) {
            ModState.PlayerData d = ModState.get(p);
            d.witherTarget = target.getUuidAsString();
            d.witherTargetAt = System.currentTimeMillis();
         }
         return ActionResult.PASS;
      });
   }

   private static void onJoin(ServerPlayerEntity p) {
      if (ModState.firstJoinMillis == 0) ModState.firstJoinMillis = System.currentTimeMillis();
      ModState.PlayerData d = ModState.get(p);
      d.name = p.getName().getString();
      d.charging = "";
      if ("NONE".equals(d.ability)) {
         d.ability = AbilityHandler.ABILITIES[p.getRandom().nextInt(AbilityHandler.ABILITIES.length)];
         p.sendMessage(Text.literal("Your ability is " + AbilityHandler.pretty(d.ability) + " (Tier 1)!"));
      }
      if (d.banned) { d.banned = false; d.deathStreak = 4; } // an operator pardoned them by hand
      if (d.pendingRevive && p.isAlive()) toSpawn(p, d);
      Effects.sync(p, d);
      ModState.save();
   }

   private static void onRespawn(ServerPlayerEntity p) {
      ModState.PlayerData d = ModState.get(p);
      if (d.pendingRevive) toSpawn(p, d);
      Effects.sync(p, d);
   }

   private static void ban(ServerPlayerEntity p, ModState.PlayerData d) {
      String reason = "Death streak 20. Another player can revive you with a Revive Beacon.";
      d.banned = true;
      p.getServerWorld().getServer().getPlayerManager().getUserBanList()
            .add(new BannedPlayerEntry(p.getPlayerConfigEntry(), new Date(), "Mod Fixes", null, reason));
      ModState.save();
      p.networkHandler.disconnect(Text.literal("You are banned. " + reason));
   }

   /** Moves a player to the surface at 0, 0 without any stored fall damage. */
   public static void toSpawn(ServerPlayerEntity p, ModState.PlayerData d) {
      ServerWorld ow = p.getServerWorld().getServer().getWorld(World.OVERWORLD);
      ow.getChunk(0, 0);
      int y = ow.getTopY(Heightmap.Type.MOTION_BLOCKING, 0, 0);
      if (y <= ow.getBottomY()) y = 100;
      p.setVelocity(Vec3d.ZERO);
      p.fallDistance = 0;
      p.teleport(ow, 0.5, y + 1, 0.5, Set.of(), 0, 0, false);
      p.fallDistance = 0;
      d.pendingRevive = false;
   }

   private static void onDeath(LivingEntity victim, DamageSource source) {
      if (!(victim instanceof ServerPlayerEntity p)) return;
      ModState.PlayerData d = ModState.get(p);
      // ANY death wipes the kill streak and tier
      d.killStreak = 0; d.tier = 1; d.tierKills = 0;
      d.deathStreak = Math.min(20, d.deathStreak + 1);
      AbilityHandler.cancelCharge(p, d);
      d.invisibleKill = false; d.dashActive = false; d.dashNegate = false; d.resistDowngradeAt = 0; d.witherTarget = null;

      Entity by = source.getAttacker();
      if (by == null) by = Blasts.clicker(source);
      if (by == null) by = victim.getPrimeAdversary();
      if (by instanceof ServerPlayerEntity killer && killer != p && killer.isAlive()) {
         ModState.PlayerData k = ModState.get(killer);
         if (k.deathStreak >= 10) {
            AbilityHandler.bar(killer, "Death streak 10+: use a Kill Streak Fixer to earn kill streaks again");
         } else {
            k.deathStreak = 0; // a player kill wipes the death streak
            k.killStreak++;
            Rules.bumpTier(k);
            Effects.sync(killer, k);
            killer.sendMessage(Text.literal("Kill streak " + k.killStreak + " - Tier " + k.tier + " (" + AbilityHandler.pretty(k.ability) + ")"));
            if (killer.isInvisible()) k.invisibleKill = true;
         }
      }
      ModState.save();
   }

   public static ActionResult useItem(PlayerEntity player, World world, Hand hand) {
      if (world.isClient()) return ActionResult.SUCCESS;
      if (!(player instanceof ServerPlayerEntity p)) return ActionResult.PASS;
      ItemStack stack = p.getStackInHand(hand);
      ModState.PlayerData d = ModState.get(p);
      if (stack.isOf(ModItems.TIER_1_TRADER) || stack.isOf(ModItems.TIER_2_TRADER)) {
         String old = d.ability;
         AbilityHandler.cancelCharge(p, d);
         d.ability = AbilityHandler.randomAbilityOther(p, old);
         if (stack.isOf(ModItems.TIER_1_TRADER)) { d.tier = 1; d.tierKills = 0; } // cooldowns are kept
         d.dashActive = false; d.dashNegate = false; d.resistDowngradeAt = 0; d.shieldTicks = 0;
         consume(p, stack);
         p.sendMessage(Text.literal("Ability changed: " + AbilityHandler.pretty(old) + " -> " + AbilityHandler.pretty(d.ability)
               + " (Tier " + d.tier + "). Kill streak kept."));
      } else if (stack.isOf(ModItems.DEATH_ANTIDOTE)) {
         if (d.deathStreak >= 1 && d.deathStreak <= 9) {
            d.deathStreak = Math.max(0, d.deathStreak - 2);
            consume(p, stack);
            p.sendMessage(Text.literal("Death streak reduced to " + d.deathStreak + "."));
         } else p.sendMessage(Text.literal("Death Antidote only works on death streak 1-9."));
      } else if (stack.isOf(ModItems.KILL_STREAK_FIXER)) {
         if (d.deathStreak >= 10) {
            d.deathStreak = 3;
            consume(p, stack);
            p.sendMessage(Text.literal("Death streak fixed: now on 3 deaths."));
         } else p.sendMessage(Text.literal("Kill Streak Fixer is only needed at death streak 10+."));
      } else if (stack.isOf(ModItems.REVIVE_BEACON)) {
         StringBuilder sb = new StringBuilder();
         ModState.PLAYERS.forEach((id, od) -> {
            if (od.deathStreak >= 20 && !id.equals(p.getUuid())) {
               sb.append(id).append('|').append(od.name == null || od.name.isEmpty() ? id.toString().substring(0, 8) : od.name).append('\n');
            }
         });
         if (sb.isEmpty()) p.sendMessage(Text.literal("No players are banned by their death streak."));
         else ServerPlayNetworking.send(p, new Payloads.BeaconOpenPayload(sb.toString()));
         return ActionResult.SUCCESS;
      } else return ActionResult.PASS;
      Effects.sync(p, d);
      ModState.save();
      return ActionResult.SUCCESS;
   }

   public static void revive(ServerPlayerEntity reviver, String uuid) {
      ItemStack held = reviver.getMainHandStack();
      if (!held.isOf(ModItems.REVIVE_BEACON)) held = reviver.getOffHandStack();
      if (!reviver.isAlive() || !held.isOf(ModItems.REVIVE_BEACON)) return;
      UUID id;
      try { id = UUID.fromString(uuid); } catch (IllegalArgumentException e) { return; }
      ModState.PlayerData td = ModState.PLAYERS.get(id);
      if (id.equals(reviver.getUuid()) || td == null || td.deathStreak < 20) {
         reviver.sendMessage(Text.literal("That player can't be revived."));
         return;
      }
      reviver.getServerWorld().getServer().getPlayerManager().getUserBanList().remove(new PlayerConfigEntry(id, td.name));
      td.banned = false;
      td.deathStreak = 4;
      td.pendingRevive = true;
      consume(reviver, held);
      reviver.sendMessage(Text.literal("Revived " + td.name + ". They can join again."));
      ModState.save();
   }

   public static void tick(MinecraftServer server) {
      long now = System.currentTimeMillis();
      for (ServerPlayerEntity p : List.copyOf(server.getPlayerManager().getPlayerList())) {
         ModState.PlayerData d = ModState.get(p);
         if (d.deathStreak >= 20) { ban(p, d); continue; }
         Vec3d pos = p.getEntityPos();
         Vec3d prev = LAST_POS.put(p.getUuid(), pos);
         Vec3d move = prev == null ? Vec3d.ZERO : pos.subtract(prev);
         MOTION.put(p.getUuid(), move.length() > 8 ? Vec3d.ZERO : move); // ignore teleports
         DimensionLock.tick(p);
         AbilityHandler.tick(p, d, now);
         if (p.age % 5 == 0 && p.isAlive()) Effects.sync(p, d);
         if (p.age % 5 == 0) Cooldowns.sync(p, d, now);
         if (p.age % 20 == 0) { Rules.scanForEgg(p); Rules.armorDurability(p, d); }
         if (p.age % 40 == 0) Rules.protectNetherite(p);
      }
      if (server.getTicks() % 10 == 0) Rules.voidGuard(server);
   }

   private static void consume(PlayerEntity p, ItemStack stack) {
      if (!p.isCreative()) stack.decrement(1);
   }
}
