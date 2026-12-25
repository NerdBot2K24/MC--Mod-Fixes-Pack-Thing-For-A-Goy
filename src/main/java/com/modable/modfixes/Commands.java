package com.modable.modfixes;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

/** /modfixes lock|unlock|auto nether|end, and /modfixes status. Operators only. */
public final class Commands {
   public static void register() {
      CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> {
         var root = CommandManager.literal("modfixes")
               .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK));
         String[] actions = {"lock", "unlock", "auto"};
         for (String action : actions) {
            var node = CommandManager.literal(action);
            for (String dim : new String[]{"nether", "end"}) {
               node.then(CommandManager.literal(dim).executes(c -> {
                  Boolean value = action.equals("auto") ? null : action.equals("lock");
                  if (dim.equals("end")) ModState.endLock = value; else ModState.netherLock = value;
                  ModState.save();
                  c.getSource().sendFeedback(() -> Text.literal(status()), true);
                  return 1;
               }));
            }
            root.then(node);
         }
         root.then(CommandManager.literal("status").executes(c -> {
            c.getSource().sendFeedback(() -> Text.literal(status()), false);
            return 1;
         }));
         dispatcher.register(root);
      });
   }

   private static String status() {
      return describe("Nether", false, ModState.netherLock, DimensionLock.NETHER_MS) + " | "
            + describe("End", true, ModState.endLock, DimensionLock.END_MS);
   }

   private static String describe(String name, boolean end, Boolean forced, long length) {
      String s = name + ": " + (DimensionLock.locked(end) ? "locked" : "open");
      if (forced != null) return s + " (set by command)";
      long left = ModState.firstJoinMillis + length - System.currentTimeMillis();
      return left > 0 && ModState.firstJoinMillis != 0 ? s + " (" + (left / 60000) + " min left)" : s;
   }
}
