package dev.modable.credit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ModableCredit implements ClientModInitializer {
   @Override
   public void onInitializeClient() {
      try {
         ClientPlayConnectionEvents.JOIN
            .register(
               (handler, sender, client) -> client.execute(
                  () -> {
                     try {
                        MutableText message = Text.literal("This Mod was created with Modable AI. Make your own at ")
                           .formatted(Formatting.GRAY)
                           .append(Text.literal("modable.dev").formatted(Formatting.GREEN));
                        client.inGameHud.getChatHud().addMessage(message);
                     } catch (LinkageError ignored2) {
                     }
                  }
               )
            );
      } catch (LinkageError ignored) {
      }
   }
}
