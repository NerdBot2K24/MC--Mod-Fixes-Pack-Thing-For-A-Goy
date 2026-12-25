package com.modable.modfixes.client;

import java.util.HashMap;
import java.util.Map;

public final class ChargeFlash {
   private static final Map<Integer, long[]> CHARGING = new HashMap<>();

   public static void set(int entity, int millis) {
      if (millis <= 0) CHARGING.remove(entity);
      else CHARGING.put(entity, new long[]{System.currentTimeMillis(), millis});
   }

   /** Flashes about once a second at first, speeding up to about six times a second. */
   public static boolean isWhite(int entity) {
      long[] c = CHARGING.get(entity);
      if (c == null) return false;
      double t = (System.currentTimeMillis() - c[0]) / 1000.0, max = c[1] / 1000.0;
      if (t > max + 0.5) { CHARGING.remove(entity); return false; }
      return (t + 2.5 * t * t / max) % 1.0 < 0.5;
   }
}
