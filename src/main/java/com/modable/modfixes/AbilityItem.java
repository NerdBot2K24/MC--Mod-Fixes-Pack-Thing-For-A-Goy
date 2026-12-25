package com.modable.modfixes;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class AbilityItem extends Item {
   public AbilityItem(Item.Settings settings) { super(settings); }

   @Override
   public ActionResult use(World world, PlayerEntity user, Hand hand) {
      return GameEvents.useItem(user, world, hand);
   }
}
