package com.littlehorizons.mod.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.BlockPotty;
import com.littlehorizons.mod.blocks.LHBlocks;
import com.littlehorizons.mod.blocks.MatDecor;

/** Invisible seat on a Potty. */
public class EntityPottySeat extends EntityToiletSeat {

    public EntityPottySeat(World world) {
        super(world, 0.02D, BlockPotty.KEY);
    }

    public EntityPottySeat(World world, int x, int y, int z, int facing) {
        this(world);
        place(x, y, z, BlockHighChair.yawOf(facing));
    }

    @Override
    protected Block seatBlock() {
        return LHBlocks.POTTY;
    }

    @Override
    public double getMountedYOffset() {
        boolean onMat = MatDecor.matAt(worldObj, blockX(), blockY(), blockZ()) >= 0;
        return onMat ? 0.2925D : 0.23D;
    }

    @Override
    protected void use(EntityPlayer player) {
        BlockPotty.use(worldObj, blockX(), blockY(), blockZ(), player);
    }
}
