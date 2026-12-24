package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Stores facing direction (0..3) for {@link BlockNightlight} and syncs it to clients. */
public class TileEntityNightlight extends TileEntityMatDecor {

    public int facing = 0;

    /** Keep facing when toggling light on/off changes metadata. */
    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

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
