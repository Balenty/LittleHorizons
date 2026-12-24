package com.littlehorizons.mod.blocks;

import net.minecraft.nbt.NBTTagCompound;

/** Holds the wool color (0..15) of a placed changing table and syncs it to clients for custom TESR rendering. */
public class TileEntityChangingTable extends TileEntityMatFurniture {

    public int color = 0;

    public int getColor() {
        return color & 15;
    }

    @Override
    public int getVariant() {
        return getColor();
    }

    @Override
    public void setVariant(int variant) {
        color = variant & 15;
        markDirty();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setByte("color", (byte) (color & 15));
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        color = tag.getByte("color") & 15;
    }
}
