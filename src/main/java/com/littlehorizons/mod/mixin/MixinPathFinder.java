package com.littlehorizons.mod.mixin;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathPoint;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.blocks.LHBlocks;

/**
 * Mobs treat Playpen Rails and closed Playpen Gates like fences. Vanilla recognizes fences by their render type, so
 * without this mobs would try to jump over them.
 */
@Mixin(PathFinder.class)
public abstract class MixinPathFinder {

    @Inject(method = "func_82565_a", at = @At("RETURN"), cancellable = true)
    private static void littlehorizons$playpenIsFence(Entity entity, int x, int y, int z, PathPoint size,
        boolean avoidWater, boolean breakDoors, boolean enterDoors, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() != 0) return; // 0 = blocked by a full block
        for (int bx = x; bx < x + size.xCoord; bx++) {
            for (int by = y; by < y + size.yCoord; by++) {
                for (int bz = z; bz < z + size.zCoord; bz++) {
                    Block block = entity.worldObj.getBlock(bx, by, bz);
                    if (block != LHBlocks.PLAYPEN_RAIL && block != LHBlocks.PLAYPEN_GATE) continue;
                    if (block.getBlocksMovement(entity.worldObj, bx, by, bz)) continue; // open gate
                    cir.setReturnValue(-3); // fence
                    return;
                }
            }
        }
    }
}
