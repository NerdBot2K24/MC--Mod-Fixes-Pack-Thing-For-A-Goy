package com.modable.modfixes.mixin;

import java.util.Optional;
import net.minecraft.block.CrafterBlock;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrafterBlock.class)
public abstract class CrafterMixin {
   /** The Crafter block has no player, so it may never make maces. */
   @Inject(method = "getCraftingRecipe", at = @At("RETURN"), cancellable = true)
   private static void modfixes$noMace(ServerWorld world, CraftingRecipeInput input,
         CallbackInfoReturnable<Optional<RecipeEntry<CraftingRecipe>>> cir) {
      Optional<RecipeEntry<CraftingRecipe>> r = cir.getReturnValue();
      if (r.isPresent() && r.get().value().craft(input, world.getRegistryManager()).isOf(Items.MACE)) cir.setReturnValue(Optional.empty());
   }
}
