package com.modable.modfixes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public final class AbilityHandler {
   public static final String[] ABILITIES = {"DASH", "GAPS", "PRESSURE", "ARMOR", "EXPLOSION"};

   private static long maxCharge(ModState.PlayerData d) { return d.tier >= 3 ? 8000L : 12000L; }

   public static void onAbilityKey(ServerPlayerEntity p, boolean pressed) {
      ModState.PlayerData d = ModState.get(p);
      long now = System.currentTimeMillis();
      if (!p.isAlive() || p.isSpectator()) return;
      if (!pressed) {
         if ("PRESSURE".equals(d.charging)) releaseSlash(p, d, now);
         else if ("EXPLOSION".equals(d.charging)) explode(p, d, now);
         return;
      }
      if (!d.charging.isEmpty()) return;
      switch (d.ability) {
         case "DASH" -> dash(p, d, now);
         case "PRESSURE" -> {
            if (ready(p, d.cdSlash, now, "Great Slash")) { d.charging = "PRESSURE"; d.chargeStart = now; bar(p, "Charging Great Slash..."); }
         }
         case "ARMOR" -> {
            if (d.tier < 2) bar(p, "Shield Bash unlocks at Tier 2");
            else if (ready(p, d.cdBash, now, "Shield Bash")) shieldBash(p, d, now);
         }
         case "EXPLOSION" -> {
            if (ready(p, d.cdBlast, now, "Explosion")) {
               d.charging = "EXPLOSION"; d.chargeStart = now;
               flash(p, (int) maxCharge(d));
               bar(p, "Charging Explosion...");
            }
         }
         case "GAPS" -> bar(p, "Gaps has no active ability");
         default -> { }
      }
   }

   private static void flash(ServerPlayerEntity p, int millis) {
      for (ServerPlayerEntity o : PlayerLookup.all(p.getServerWorld().getServer())) {
         ServerPlayNetworking.send(o, new Payloads.ChargePayload(p.getId(), millis));
      }
   }

   public static void cancelCharge(ServerPlayerEntity p, ModState.PlayerData d) {
      if ("EXPLOSION".equals(d.charging)) flash(p, 0);
      d.charging = "";
   }

   public static void tick(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      if ("EXPLOSION".equals(d.charging) && now - d.chargeStart >= maxCharge(d)) explode(p, d, now);
      switch (d.ability) {
         case "DASH" -> tickDash(p, d, now);
         case "GAPS" -> tickGaps(p, d, now);
         case "ARMOR" -> tickArmor(p, d);
         default -> { }
      }
   }

   private static void explode(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      float f = Math.min(1F, (now - d.chargeStart) / (float) maxCharge(d));
      cancelCharge(p, d);
      // damage before armor at the center: 4 -> 16 (Tier 4: 5 -> 18)
      float damage = d.tier >= 4 ? 5 + 13 * f : 4 + 12 * f;
      double radius = 3 + 3 * f + (d.tier >= 4 ? 1 : 0);
      ServerWorld sw = p.getServerWorld();
      DamageSource source = new DamageSource(sw.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOrThrow(Blasts.TYPE), null, p);
      for (LivingEntity e : living(p, p.getBoundingBox().expand(radius))) {
         double dist = e.getEntityPos().distanceTo(p.getEntityPos());
         if (dist > radius || !p.canSee(e)) continue;
         if (!e.damage(sw, source, damage * (float) (1 - 0.5 * dist / radius))) continue;
         Vec3d push = e.getEntityPos().subtract(p.getEntityPos()).normalize()
               .multiply((0.6 + f) * (1 - e.getAttributeValue(EntityAttributes.EXPLOSION_KNOCKBACK_RESISTANCE)));
         e.addVelocity(push.x, 0.4, push.z);
         e.knockedBack = true;
      }
      sw.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
      sw.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.PLAYERS, 3F, 1F);
      d.cdBlast = now + 60000L;
      bar(p, "Explosion!");
   }

   private static void dash(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      int max = d.tier >= 2 ? 2 : 1;
      if (d.dashCharges <= 0) { bar(p, "Dash recharging: " + (Math.max(0, d.dashRechargeAt - now) + 999) / 1000 + "s"); return; }
      d.dashCharges = Math.min(d.dashCharges, max) - 1;
      if (d.dashRechargeAt == 0) d.dashRechargeAt = now + 40000L;
      Vec3d dir = p.getRotationVector().normalize();
      double speed = Math.max(1.15, GameEvents.motion(p).length()) * (d.tier >= 4 ? 4 : 2);
      p.setVelocity(dir.x * speed, dir.y * speed + 0.15, dir.z * speed);
      p.knockedBack = true; // sends the velocity to the player's own game
      d.dashNegate = true; d.dashActive = true; d.dashAirborne = false; d.dashTicks = 0;
      d.dashStartY = d.dashMinY = p.getY();
      if (d.tier >= 3) {
         for (LivingEntity e : living(p, p.getBoundingBox().stretch(dir.multiply(6)).expand(1.5))) {
            if (p.canSee(e)) strike(p, e, 2F);
         }
      }
      bar(p, "Dash! Charges: " + d.dashCharges + "/" + max);
   }

   private static void tickDash(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      int max = d.tier >= 2 ? 2 : 1;
      d.dashCharges = Math.min(d.dashCharges, max);
      if (d.dashCharges >= max) d.dashRechargeAt = 0;
      else if (d.dashRechargeAt == 0) d.dashRechargeAt = now + 40000L;
      else if (now >= d.dashRechargeAt) {
         d.dashCharges++;
         d.dashRechargeAt = d.dashCharges < max ? now + 40000L : 0;
         bar(p, "Dash charge " + d.dashCharges + "/" + max);
      }
      if (!d.dashActive) return;
      d.dashTicks++;
      d.dashMinY = Math.min(d.dashMinY, p.getY());
      if (!p.isOnGround()) d.dashAirborne = true;
      // wait for the player's game to leave the ground before treating them as landed
      else if (d.dashAirborne || d.dashTicks > 20) {
         if (d.tier >= 4 && d.dashStartY - d.dashMinY >= 9) {
            for (LivingEntity e : living(p, p.getBoundingBox().expand(3))) {
               if (!p.canSee(e) || !strike(p, e, 4F)) continue;
               e.addVelocity(0, 1.2, 0);
               e.knockedBack = true;
            }
            bar(p, "Ground Slam!");
         }
         d.dashActive = false;
         d.dashNegate = false;
      }
   }

   private static void releaseSlash(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      d.charging = "";
      double max = d.tier >= 2 ? 7.5 : 10;
      double held = Math.min(max, (now - d.chargeStart) / 1000.0);
      float damage = (float) (3 + 13 * held / max);
      double range = d.tier >= 3 ? 7.5 : 5, width = d.tier >= 4 ? 5 : 2.5;
      Vec3d dir = p.getRotationVector().normalize();
      for (LivingEntity e : living(p, p.getBoundingBox().stretch(dir.multiply(range + 2)).expand(width + 2))) {
         Vec3d rel = e.getBoundingBox().getCenter().subtract(p.getEyePos());
         double fwd = rel.dotProduct(dir);
         if (fwd < 0 || fwd > range || rel.subtract(dir.multiply(fwd)).length() > width / 2 + 0.8 || !p.canSee(e)) continue;
         float dealt = d.tier >= 4 ? damage - (float) (fwd / 2) : damage;
         if (dealt > 0) strike(p, e, dealt);
      }
      d.cdSlash = now + 60000L;
      bar(p, "Great Slash!");
   }

   private static void shieldBash(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      Vec3d dir = p.getRotationVector().normalize();
      for (LivingEntity e : living(p, p.getBoundingBox().stretch(dir.multiply(3.5)).expand(2.5))) {
         Vec3d rel = e.getEntityPos().subtract(p.getEntityPos()).normalize();
         if (rel.dotProduct(dir) < 0.35 || !p.canSee(e) || !strike(p, e, 3F)) continue;
         e.setVelocity(rel.x * 2.4, 0.6, rel.z * 2.4);
         e.knockedBack = true;
      }
      d.cdBash = now + 35000L;
      bar(p, "Shield Bash!");
   }

   private static void tickGaps(ServerPlayerEntity p, ModState.PlayerData d, long now) {
      StatusEffectInstance abs = p.getStatusEffect(StatusEffects.ABSORPTION);
      if (abs != null && abs.getAmplifier() == 0 && abs.getDuration() > 2000 && abs.getDuration() <= 2400) {
         p.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, abs.getDuration(), 1, false, false, true));
      }
      if (d.tier < 4) return;
      StatusEffectInstance res = p.getStatusEffect(StatusEffects.RESISTANCE);
      if (res != null && res.getAmplifier() == 0 && res.getDuration() > 5000 && d.resistDowngradeAt == 0) {
         p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 1800, 1, false, false, true));
         d.resistDowngradeAt = now + 90000L;
      }
      if (d.resistDowngradeAt > 0 && now >= d.resistDowngradeAt) {
         if (p.hasStatusEffect(StatusEffects.RESISTANCE)) {
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 3600, 0, false, false, true));
         }
         d.resistDowngradeAt = 0;
      }
   }

   private static void tickArmor(ServerPlayerEntity p, ModState.PlayerData d) {
      if (!p.isUsingItem() || !p.getActiveItem().isOf(Items.SHIELD)) { d.shieldTicks = 0; return; }
      if (++d.shieldTicks >= 60 && !p.hasStatusEffect(StatusEffects.REGENERATION)) {
         p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0, false, false, true));
      }
   }

   public static void playerSwap(ServerPlayerEntity p) {
      ModState.PlayerData d = ModState.get(p);
      long now = System.currentTimeMillis();
      if (!p.isAlive() || p.isSpectator()) return;
      if (d.killStreak < 12) { bar(p, "Player Swap unlocks at kill streak 12"); return; }
      if (!ready(p, d.cdSwap, now, "Player Swap")) return;
      Vec3d look = p.getRotationVector().normalize();
      ServerPlayerEntity target = null;
      double best = 8;
      for (ServerPlayerEntity o : PlayerLookup.all(p.getServerWorld().getServer())) {
         if (o == p || !o.isAlive() || o.isSpectator() || o.getServerWorld() != p.getServerWorld()) continue;
         Vec3d rel = o.getEntityPos().add(0, 1, 0).subtract(p.getEyePos());
         if (rel.length() <= best && rel.normalize().dotProduct(look) >= 0.75 && p.canSee(o)) { target = o; best = rel.length(); }
      }
      if (target == null) { bar(p, "Player Swap: no player in front within 8 blocks"); return; }
      Vec3d a = p.getEntityPos(), b = target.getEntityPos(), av = GameEvents.motion(p), bv = GameEvents.motion(target);
      p.requestTeleport(b.x, b.y, b.z);
      target.requestTeleport(a.x, a.y, a.z);
      p.setVelocity(bv); p.knockedBack = true;
      target.setVelocity(av); target.knockedBack = true;
      d.cdSwap = now + 330000L;
      bar(p, "Player Swap!");
      bar(target, "Swapped with " + p.getName().getString());
   }

   public static void witherCrit(ServerPlayerEntity p) {
      ModState.PlayerData d = ModState.get(p);
      long now = System.currentTimeMillis();
      if (!p.isAlive() || p.isSpectator()) return;
      if (d.killStreak < 15) { bar(p, "Wither Crit unlocks at kill streak 15"); return; }
      if (!ready(p, d.cdWither, now, "Wither Crit")) return;
      if (d.witherTarget == null || now - d.witherTargetAt > 10000) { bar(p, "Land a critical hit on a player first"); return; }
      ServerPlayerEntity target = p.getServerWorld().getServer().getPlayerManager().getPlayer(UUID.fromString(d.witherTarget));
      d.witherTarget = null;
      if (target == null || target.getServerWorld() != p.getServerWorld() || target.squaredDistanceTo(p) > 400) {
         bar(p, "Critical target is out of range");
         return;
      }
      target.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 240, 1, false, true, true), p);
      d.cdWither = now + 80000L;
      bar(p, "Wither Crit!");
   }

   /** Ability damage: credits the attacker, so kills count. */
   private static boolean strike(ServerPlayerEntity p, LivingEntity e, float amount) {
      return e.damage(p.getServerWorld(), p.getDamageSources().indirectMagic(null, p), amount);
   }

   private static List<LivingEntity> living(ServerPlayerEntity p, Box box) {
      List<LivingEntity> out = new ArrayList<>();
      for (Entity e : p.getServerWorld().getOtherEntities(p, box, x -> x instanceof LivingEntity && x.isAlive())) out.add((LivingEntity) e);
      return out;
   }

   private static boolean ready(ServerPlayerEntity p, long until, long now, String name) {
      if (now >= until) return true;
      bar(p, name + " cooldown: " + (until - now + 999) / 1000 + "s");
      return false;
   }

   public static void bar(ServerPlayerEntity p, String message) { p.sendMessage(Text.literal(message), true); }

   public static String randomAbilityOther(ServerPlayerEntity p, String current) {
      List<String> options = new ArrayList<>(List.of(ABILITIES));
      options.remove(current);
      return options.get(p.getRandom().nextInt(options.size()));
   }

   public static String pretty(String a) {
      return a.charAt(0) + a.substring(1).toLowerCase(Locale.ROOT);
   }
}
