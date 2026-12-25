package com.modable.modfixes;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModFixes implements ModInitializer {
   public static final String MOD_ID = "modfixes";
   public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
   private static int ticks;

   public static Identifier id(String path) { return Identifier.of(MOD_ID, path); }

   @Override
   public void onInitialize() {
      ModItems.register();
      Payloads.register();
      GameEvents.register();
      Commands.register();
      ServerLifecycleEvents.SERVER_STARTED.register(ModState::init);
      ServerLifecycleEvents.SERVER_STOPPING.register(s -> ModState.save());
      ServerTickEvents.END_SERVER_TICK.register(s -> {
         GameEvents.tick(s);
         if (++ticks % 600 == 0) ModState.save();
      });
   }
}
