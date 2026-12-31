package com.littlehorizons.mod.entity;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.BlockDunny;
import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.LHBlocks;

/** Invisible seat on a Dunny. */
public class EntityDunnySeat extends EntityToiletSeat {

    public EntityDunnySeat(World world) {
        super(world, 0.02D, BlockDunny.KEY);
    }

    public EntityDunnySeat(World world, int x, int y, int z, int facing) {
        this(world);
        place(x, y, z, BlockHighChair.yawOf(facing));
    }

    @Override
    protected Block seatBlock() {
        return LHBlocks.DUNNY;
    }

    /** The seat of the model is 6 pixels high, the one of the Potty 5. */
    @Override
    public double getMountedYOffset() {
        return 0.2925D;
    }

    @Override
    protected void use(EntityPlayer player) {
        BlockDunny.use(worldObj, blockX(), blockY(), blockZ(), player);
    }
}
