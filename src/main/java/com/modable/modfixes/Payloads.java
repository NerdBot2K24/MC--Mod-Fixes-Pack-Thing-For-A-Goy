package com.modable.modfixes;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public final class Payloads {
   public static void register() {
      PayloadTypeRegistry.playC2S().register(AbilityPayload.ID, AbilityPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(KeyPayload.ID, KeyPayload.CODEC);
      PayloadTypeRegistry.playC2S().register(RevivePayload.ID, RevivePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(BeaconOpenPayload.ID, BeaconOpenPayload.CODEC);
      PayloadTypeRegistry.playS2C().register(ChargePayload.ID, ChargePayload.CODEC);
      PayloadTypeRegistry.playS2C().register(CooldownPayload.ID, CooldownPayload.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(AbilityPayload.ID, (payload, context) ->
            context.server().execute(() -> AbilityHandler.onAbilityKey(context.player(), payload.pressed())));
      ServerPlayNetworking.registerGlobalReceiver(KeyPayload.ID, (payload, context) -> context.server().execute(() -> {
         if (payload.kind() == 1) AbilityHandler.playerSwap(context.player());
         else AbilityHandler.witherCrit(context.player());
      }));
      ServerPlayNetworking.registerGlobalReceiver(RevivePayload.ID, (payload, context) ->
            context.server().execute(() -> GameEvents.revive(context.player(), payload.uuid())));
   }

   public record AbilityPayload(boolean pressed) implements CustomPayload {
      public static final CustomPayload.Id<AbilityPayload> ID = new CustomPayload.Id<>(ModFixes.id("ability"));
      public static final PacketCodec<RegistryByteBuf, AbilityPayload> CODEC =
            PacketCodec.of((v, buf) -> buf.writeBoolean(v.pressed()), buf -> new AbilityPayload(buf.readBoolean()));
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }

   public record KeyPayload(int kind) implements CustomPayload {
      public static final CustomPayload.Id<KeyPayload> ID = new CustomPayload.Id<>(ModFixes.id("key"));
      public static final PacketCodec<RegistryByteBuf, KeyPayload> CODEC =
            PacketCodec.of((v, buf) -> buf.writeVarInt(v.kind()), buf -> new KeyPayload(buf.readVarInt()));
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }

   public record RevivePayload(String uuid) implements CustomPayload {
      public static final CustomPayload.Id<RevivePayload> ID = new CustomPayload.Id<>(ModFixes.id("revive"));
      public static final PacketCodec<RegistryByteBuf, RevivePayload> CODEC =
            PacketCodec.of((v, buf) -> buf.writeString(v.uuid()), buf -> new RevivePayload(buf.readString()));
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }

   public record BeaconOpenPayload(String data) implements CustomPayload {
      public static final CustomPayload.Id<BeaconOpenPayload> ID = new CustomPayload.Id<>(ModFixes.id("beacon_open"));
      public static final PacketCodec<RegistryByteBuf, BeaconOpenPayload> CODEC =
            PacketCodec.of((v, buf) -> buf.writeString(v.data()), buf -> new BeaconOpenPayload(buf.readString()));
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }

   public record ChargePayload(int entity, int millis) implements CustomPayload {
      public static final CustomPayload.Id<ChargePayload> ID = new CustomPayload.Id<>(ModFixes.id("charge"));
      public static final PacketCodec<RegistryByteBuf, ChargePayload> CODEC = PacketCodec.of(
            (v, buf) -> { buf.writeVarInt(v.entity()); buf.writeVarInt(v.millis()); },
            buf -> new ChargePayload(buf.readVarInt(), buf.readVarInt()));
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }

   public record CooldownPayload(int[] remaining, int dashCharges, int dashMax) implements CustomPayload {
      public static final CustomPayload.Id<CooldownPayload> ID = new CustomPayload.Id<>(ModFixes.id("cooldowns"));
      public static final PacketCodec<RegistryByteBuf, CooldownPayload> CODEC = PacketCodec.of(
            (v, buf) -> {
               for (int left : v.remaining()) buf.writeVarInt(left);
               buf.writeVarInt(v.dashCharges()); buf.writeVarInt(v.dashMax());
            },
            buf -> {
               int[] left = new int[Cooldowns.COUNT];
               for (int i = 0; i < left.length; i++) left[i] = buf.readVarInt();
               return new CooldownPayload(left, buf.readVarInt(), buf.readVarInt());
            });
      @Override public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
   }
}
