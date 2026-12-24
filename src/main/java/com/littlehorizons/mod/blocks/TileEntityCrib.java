package com.littlehorizons.mod.blocks;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Stores the wood/color style (0..3) of a placed {@link BlockCrib} and syncs it to clients. */
public class TileEntityCrib extends TileEntityMatFurniture {

    public int style = 0;

    /** Keep the TileEntity (style and mat) when BlockBed toggles the occupied metadata bit on sleep/wake. */
    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock != newBlock;
    }

    public int getStyle() {
        return style & 3;
    }

    @Override
    public int getVariant() {
        return getStyle();
    }

    @Override
    public void setVariant(int variant) {
        style = variant & 3;
        markDirty();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("style", (byte) (style & 3));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        style = tag.getByte("style") & 3;
    }
}
