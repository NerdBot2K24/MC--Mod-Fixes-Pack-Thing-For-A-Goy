package com.modable.modfixes.mixin;

import com.modable.modfixes.Blasts;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({BedBlock.class, RespawnAnchorBlock.class})
public abstract class ExplosiveBlockMixin {
   @Inject(method = "onUse", at = @At("HEAD"))
   private void modfixes$start(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
      if (player instanceof ServerPlayerEntity p) Blasts.bedUser = p;
   }

   @Inject(method = "onUse", at = @At("RETURN"))
   private void modfixes$end(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit, CallbackInfoReturnable<ActionResult> cir) {
      Blasts.bedUser = null;
   }
}
