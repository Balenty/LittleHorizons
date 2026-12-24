package com.littlehorizons.mod.blocks;

import net.minecraft.nbt.NBTTagCompound;

/** Stores facing direction (0..3) for {@link BlockToyBlocks} and syncs it to clients. */
public class TileEntityToyBlocks extends TileEntityMatDecor {

    public int facing = 0;

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("facing", (byte) (facing & 3));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        facing = tag.getByte("facing") & 3;
    }
}
