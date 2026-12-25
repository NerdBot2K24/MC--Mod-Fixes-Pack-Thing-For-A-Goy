package com.modable.modfixes.client;

import com.modable.modfixes.Cooldowns;
import com.modable.modfixes.Payloads;
import com.modable.modfixes.mixin.BossBarHudAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

/** Boss-bar style cooldown bars. Drawn by hand because vanilla boss bars have no orange. */
public final class CooldownHud {
   private static final String[] NAMES = {"Dash", "Pressure: Great Slash", "Armor: Shield Bash", "Explosion",
         "Gaps: Resistance II", "Player Swap", "Wither Crit"};
   // full length of each cooldown, matching the server
   private static final int[] TOTALS = {40000, 60000, 35000, 60000, 90000, 330000, 80000};
   //                                   purple      red         blue        orange      green       yellow      yellow
   private static final int[] COLORS = {0xFFB04DFF, 0xFFFF3B3B, 0xFF3B7BFF, 0xFFFF8C1A, 0xFF3DDC4A, 0xFFFFE135, 0xFFFFE135};
   private static final int WIDTH = 182, HEIGHT = 5, SPACING = 19;
   private static final long[] ENDS = new long[Cooldowns.COUNT];
   private static int dashCharges, dashMax;

   public static void set(Payloads.CooldownPayload payload) {
      long now = System.currentTimeMillis();
      for (int i = 0; i < ENDS.length; i++) ENDS[i] = now + payload.remaining()[i];
      dashCharges = payload.dashCharges();
      dashMax = payload.dashMax();
   }

   public static void clear() { java.util.Arrays.fill(ENDS, 0L); }

   public static void render(DrawContext context, RenderTickCounter tickCounter) {
      MinecraftClient client = MinecraftClient.getInstance();
      long now = System.currentTimeMillis();
      // start underneath any vanilla boss bars (dragon, wither, raid)
      int bosses = ((BossBarHudAccessor) client.inGameHud.getBossBarHud()).modfixes$getBossBars().size();
      int y = 12;
      for (int i = 0; i < bosses && y < context.getScaledWindowHeight() / 3; i++) y += SPACING;
      int x = context.getScaledWindowWidth() / 2 - WIDTH / 2;
      for (int i = 0; i < ENDS.length; i++) {
         long left = ENDS[i] - now;
         if (left <= 0) continue;
         String name = NAMES[i];
         if (i == Cooldowns.DASH) name += " (" + dashCharges + "/" + dashMax + " charges)";
         context.drawCenteredTextWithShadow(client.textRenderer, name + " - " + (left + 999) / 1000 + "s",
               context.getScaledWindowWidth() / 2, y - 9, COLORS[i]);
         int filled = (int) Math.ceil(WIDTH * Math.min(1.0, left / (double) TOTALS[i]));
         context.fill(x - 1, y - 1, x + WIDTH + 1, y + HEIGHT + 1, 0xFF000000);
         context.fill(x, y, x + WIDTH, y + HEIGHT, 0xFF333333);
         context.fill(x, y, x + filled, y + HEIGHT, COLORS[i]);
         y += SPACING;
      }
   }
}
