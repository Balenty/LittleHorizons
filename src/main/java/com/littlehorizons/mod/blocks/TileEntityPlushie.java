package com.littlehorizons.mod.blocks;

import net.minecraft.nbt.NBTTagCompound;

/** Stores animal variant (0..4) and facing (0..3) for {@link BlockPlushie}. */
public class TileEntityPlushie extends TileEntityMatDecor {

    public int variant = 0;
    public int facing = 0;

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("variant", (byte) variant);
        tag.setByte("facing", (byte) (facing & 3));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        variant = tag.getByte("variant") & 255;
        facing = tag.getByte("facing") & 3;
    }
}
