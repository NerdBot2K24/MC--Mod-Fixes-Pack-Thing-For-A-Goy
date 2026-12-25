package com.modable.modfixes.client;

import com.modable.modfixes.Payloads;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

/** A grid of player heads; click one to revive that player. */
public class BeaconScreen extends Screen {
   private record Entry(String uuid, String name, ItemStack head) { }
   private static final int COLS = 4, ROWS = 3, W = 76, H = 54, TOP = 52;
   private final List<Entry> entries = new ArrayList<>();
   private int page;

   public BeaconScreen(String data) {
      super(Text.literal("Revive Beacon"));
      for (String line : data.split("\n")) {
         String[] parts = line.split("\\|", 2);
         if (parts.length != 2) continue;
         ItemStack head = new ItemStack(Items.PLAYER_HEAD);
         head.set(DataComponentTypes.PROFILE, ProfileComponent.ofDynamic(UUID.fromString(parts[0])));
         entries.add(new Entry(parts[0], parts[1], head));
      }
   }

   private int cellX(int i) { return width / 2 - COLS * W / 2 + (i % COLS) * W + W / 2; }
   private int cellY(int i) { return TOP + (i / COLS) * H; }
   private List<Entry> shown() { return entries.subList(page * COLS * ROWS, Math.min(entries.size(), (page + 1) * COLS * ROWS)); }

   @Override
   protected void init() {
      List<Entry> list = shown();
      for (int i = 0; i < list.size(); i++) {
         Entry e = list.get(i);
         addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
            ClientPlayNetworking.send(new Payloads.RevivePayload(e.uuid()));
            close();
         }).dimensions(cellX(i) - 20, cellY(i), 40, 40).tooltip(Tooltip.of(Text.literal("Revive " + e.name()))).build());
      }
      int pages = (entries.size() + COLS * ROWS - 1) / (COLS * ROWS);
      if (pages > 1) {
         addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> turn(-1, pages)).dimensions(width / 2 - 44, TOP + ROWS * H, 40, 20).build());
         addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> turn(1, pages)).dimensions(width / 2 + 4, TOP + ROWS * H, 40, 20).build());
      }
   }

   private void turn(int by, int pages) {
      page = Math.floorMod(page + by, pages);
      clearAndInit();
   }

   @Override
   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 20, 0xFFFFFFFF);
      context.drawCenteredTextWithShadow(textRenderer, "Click a head to revive", width / 2, 34, 0xFFAAAAAA);
      List<Entry> list = shown();
      for (int i = 0; i < list.size(); i++) {
         context.getMatrices().pushMatrix();
         context.getMatrices().translate((float) (cellX(i) - 16), (float) (cellY(i) + 4));
         context.getMatrices().scale(2F, 2F);
         context.drawItem(list.get(i).head(), 0, 0);
         context.getMatrices().popMatrix();
         context.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(list.get(i).name(), W - 4), cellX(i), cellY(i) + 43, 0xFFFFFFFF);
      }
   }

   @Override
   public boolean shouldPause() { return false; }
}
