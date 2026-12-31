package com.littlehorizons.mod.entity;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.littlehorizons.mod.blocks.BlockHighChair;
import com.littlehorizons.mod.blocks.LHBlocks;

/** Invisible seat in a High Chair. */
public class EntityHighChairSeat extends EntitySeat {

    public EntityHighChairSeat(World world) {
        super(world, 0.08D);
    }

    public EntityHighChairSeat(World world, int x, int y, int z, int facing) {
        this(world);
        place(x, y, z, BlockHighChair.yawOf(facing));
    }

    @Override
    protected Block seatBlock() {
        return LHBlocks.HIGH_CHAIR;
    }

    @Override
    public double getMountedYOffset() {
        return 0.73D;
    }
}
