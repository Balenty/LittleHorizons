package com.littlehorizons.mod.mixin;

import net.minecraft.block.BlockFence;
import net.minecraft.world.IBlockAccess;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.blocks.LHBlocks;

/** Fences reach out to a Playpen Rail next to them, as the rail does to them. */
@Mixin(BlockFence.class)
public abstract class MixinBlockFence {

    @Inject(method = "canConnectFenceTo", at = @At("HEAD"), cancellable = true)
    private void littlehorizons$connectToRail(IBlockAccess world, int x, int y, int z,
        CallbackInfoReturnable<Boolean> cir) {
        if (LHBlocks.PLAYPEN_RAIL != null && world.getBlock(x, y, z) == LHBlocks.PLAYPEN_RAIL) cir.setReturnValue(true);
    }
}
