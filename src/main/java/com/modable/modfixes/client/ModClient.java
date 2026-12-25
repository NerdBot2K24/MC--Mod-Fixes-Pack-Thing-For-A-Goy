package com.modable.modfixes.client;

import com.modable.modfixes.ModFixes;
import com.modable.modfixes.Payloads;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

public class ModClient implements ClientModInitializer {
   private static boolean abilityHeld;

   private static KeyBinding key(String name, int code) {
      return KeyBindingHelper.registerKeyBinding(new KeyBinding("key.modfixes." + name, InputUtil.Type.KEYSYM, code, KeyBinding.Category.GAMEPLAY));
   }

   @Override
   public void onInitializeClient() {
      KeyBinding ability = key("ability", 86), swap = key("swap", 82), wither = key("wither", 71);
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         if (client.player == null) { abilityHeld = false; return; }
         if (ability.isPressed() != abilityHeld) {
            abilityHeld = ability.isPressed();
            ClientPlayNetworking.send(new Payloads.AbilityPayload(abilityHeld));
         }
         if (swap.wasPressed()) ClientPlayNetworking.send(new Payloads.KeyPayload(1));
         if (wither.wasPressed()) ClientPlayNetworking.send(new Payloads.KeyPayload(2));
      });
      ClientPlayNetworking.registerGlobalReceiver(Payloads.BeaconOpenPayload.ID, (payload, context) ->
            context.client().execute(() -> context.client().setScreen(new BeaconScreen(payload.data()))));
      ClientPlayNetworking.registerGlobalReceiver(Payloads.ChargePayload.ID, (payload, context) ->
            context.client().execute(() -> ChargeFlash.set(payload.entity(), payload.millis())));
      ClientPlayNetworking.registerGlobalReceiver(Payloads.CooldownPayload.ID, (payload, context) ->
            context.client().execute(() -> CooldownHud.set(payload)));
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> CooldownHud.clear());
      HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, ModFixes.id("cooldowns"), CooldownHud::render);
   }
}
