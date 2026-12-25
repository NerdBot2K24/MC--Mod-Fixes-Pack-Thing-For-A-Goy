package com.modable.modfixes;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.NetherPortalBlock;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public final class DimensionLock {
   private static final long HOUR = 3_600_000L;
   public static final long NETHER_MS = 2 * HOUR;
   public static final long END_MS = 72 * HOUR; // the start of day 4
   private static final Map<UUID, Vec3d> LAST = new HashMap<>();

   public static void reset() { LAST.clear(); }

   public static boolean locked(boolean end) {
      Boolean forced = end ? ModState.endLock : ModState.netherLock;
      if (forced != null) return forced;
      return ModState.firstJoinMillis != 0 && System.currentTimeMillis() - ModState.firstJoinMillis < (end ? END_MS : NETHER_MS);
   }

   public static void tick(ServerPlayerEntity p) {
      if (p.isSpectator() || !p.isAlive()) return;
      ServerWorld world = p.getServerWorld();
      RegistryKey<World> key = world.getRegistryKey();
      if (key == World.OVERWORLD) {
         Block at = world.getBlockState(p.getBlockPos()).getBlock();
         Block head = world.getBlockState(p.getBlockPos().up()).getBlock();
         if (p.isOnGround() && !(at instanceof NetherPortalBlock) && !(head instanceof NetherPortalBlock) && at != Blocks.END_PORTAL) {
            LAST.put(p.getUuid(), p.getEntityPos());
         }
         return;
      }
      boolean end = key == World.END;
      if (!(end || key == World.NETHER) || !locked(end)) return;
      Vec3d back = LAST.get(p.getUuid());
      if (back == null) GameEvents.toSpawn(p, ModState.get(p));
      else p.teleport(world.getServer().getWorld(World.OVERWORLD), back.x, back.y, back.z, Set.of(), p.getYaw(), p.getPitch(), false);
      AbilityHandler.bar(p, "The " + (end ? "End" : "Nether") + " is locked.");
   }
}
