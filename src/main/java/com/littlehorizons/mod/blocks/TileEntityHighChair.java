package com.littlehorizons.mod.blocks;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The two places on the tray of a {@link BlockHighChair}, one item each. Synced, so everybody sees the food. */
public class TileEntityHighChair extends TileEntityMatDecor {

    public static final int PLACES = 2;

    private final ItemStack[] tray = new ItemStack[PLACES];

    public ItemStack get(int place) {
        return tray[place];
    }

    public void set(int place, ItemStack stack) {
        tray[place] = stack != null && stack.stackSize > 0 ? stack : null;
        changed();
    }

    public void changed() {
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    /** Puts one item of the stack on the place, or on the other one if it is taken. The caller empties the hand. */
    public boolean put(ItemStack stack, int place) {
        if (tray[place] != null) place = 1 - place;
        if (tray[place] != null) return false;
        ItemStack one = stack.copy();
        one.stackSize = 1;
        set(place, one);
        return true;
    }

    /** Takes the item off the place, or off the other one if it is empty. Null if the whole tray is empty. */
    public ItemStack take(int place) {
        if (tray[place] == null) place = 1 - place;
        ItemStack stack = tray[place];
        if (stack != null) set(place, null);
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB
            .getBoundingBox(xCoord - 0.5D, yCoord, zCoord - 0.5D, xCoord + 1.5D, yCoord + 2.0D, zCoord + 1.5D);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < PLACES; i++) {
            if (tray[i] != null) tag.setTag("tray" + i, tray[i].writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < PLACES; i++) {
            tray[i] = tag.hasKey("tray" + i, 10) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("tray" + i))
                : null;
        }
    }
}
