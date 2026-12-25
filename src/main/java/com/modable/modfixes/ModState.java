package com.modable.modfixes;

import net.minecraft.server.MinecraftServer;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.WorldSavePath;

public final class ModState {
   private static final Gson GSON = new GsonBuilder().create();
   private static Path file;
   public static final Map<UUID, PlayerData> PLAYERS = new ConcurrentHashMap<>();
   public static long firstJoinMillis;
   public static int macesCrafted;
   public static String eggOwner;
   public static final List<String> netheriteCrafted = new ArrayList<>();
   public static Boolean netherLock, endLock; // null = follow the timer

   public static PlayerData get(ServerPlayerEntity p) { return PLAYERS.computeIfAbsent(p.getUuid(), id -> new PlayerData()); }
   public static PlayerData getIfPresent(ServerPlayerEntity p) { return PLAYERS.get(p.getUuid()); }

   public static void init(MinecraftServer server) {
      PLAYERS.clear(); netheriteCrafted.clear();
      firstJoinMillis = 0; macesCrafted = 0; eggOwner = null; netherLock = null; endLock = null;
      DimensionLock.reset();
      file = server.getSavePath(WorldSavePath.ROOT).resolve("modfixes.json");
      if (!Files.exists(file)) return;
      try {
         Saved s = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Saved.class);
         if (s == null) throw new IOException("empty save file");
         if (s.players != null) s.players.forEach((k, v) -> {
            if ("FIRE".equals(v.ability)) v.ability = "EXPLOSION";
            v.charging = "";
            PLAYERS.put(UUID.fromString(k), v);
         });
         firstJoinMillis = s.firstJoinMillis; macesCrafted = s.macesCrafted; eggOwner = s.eggOwner;
         if (s.netheriteCrafted != null) netheriteCrafted.addAll(s.netheriteCrafted);
         netherLock = s.netherLock; endLock = s.endLock;
      } catch (Exception e) {
         ModFixes.LOGGER.error("modfixes.json is unreadable; keeping a copy as modfixes.json.broken", e);
         try { Files.copy(file, file.resolveSibling("modfixes.json.broken"), StandardCopyOption.REPLACE_EXISTING); }
         catch (IOException ignored) { }
      }
   }

   public static void save() {
      if (file == null) return;
      Saved s = new Saved();
      PLAYERS.forEach((k, v) -> s.players.put(k.toString(), v));
      s.firstJoinMillis = firstJoinMillis; s.macesCrafted = macesCrafted; s.eggOwner = eggOwner;
      s.netheriteCrafted = new ArrayList<>(netheriteCrafted);
      s.netherLock = netherLock; s.endLock = endLock;
      try {
         Path tmp = file.resolveSibling("modfixes.json.tmp");
         Files.writeString(tmp, GSON.toJson(s), StandardCharsets.UTF_8);
         Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException e) {
         ModFixes.LOGGER.warn("Could not save mod state", e);
      }
   }

   public static final class PlayerData {
      public String ability = "NONE", name = "", charging = "";
      public int tier = 1, tierKills, killStreak, deathStreak, dashCharges = 1, shieldTicks;
      public long dashRechargeAt, chargeStart, cdSlash, cdBash, cdBlast, cdSwap, cdWither, nextPearlAt, resistDowngradeAt, witherTargetAt;
      public boolean dashNegate, dashActive, dashAirborne, invisibleKill, pendingRevive, banned;
      public double dashStartY, dashMinY;
      public int dashTicks;
      public String witherTarget;
   }

   private static final class Saved {
      Map<String, PlayerData> players = new HashMap<>();
      long firstJoinMillis;
      int macesCrafted;
      String eggOwner;
      List<String> netheriteCrafted;
      Boolean netherLock, endLock;
   }
}
