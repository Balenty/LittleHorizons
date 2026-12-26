package com.littlehorizons.mod.blocks;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;

import com.littlehorizons.mod.items.ItemCleaningTool;
import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.items.ItemDiaperBooster;
import com.littlehorizons.mod.items.LHItems;
import com.littlehorizons.mod.undergarment.Undergarment;

/** 18-slot inventory for {@link BlockDiaperPail}, compatible with hoppers and GregTech item pipes. */
public class TileEntityDiaperPail extends TileEntityMatDecor implements ISidedInventory {

    public static final int SLOTS = 18;
    private static final int[] ALL_SLOTS = { 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17 };

    private final ItemStack[] items = new ItemStack[SLOTS];

    public static boolean isItemAllowed(ItemStack stack) {
        if (stack == null) return true;
        Item item = stack.getItem();
        // The Void Diaper is never thrown away (empty it in a Centrifuge instead).
        if (item instanceof ItemDiaper) return !ItemDiaper.getType(stack)
            .isVoid();
        return item == Item.getItemFromBlock(LHBlocks.UNDERPAD) || item == LHItems.FECES
            || item instanceof ItemCleaningTool
            || item instanceof ItemDiaperBooster;
    }

    /**
     * True if a machine can clean or recycle {@code stack}. Automation only gets these items: the input filter of
     * GregTech looks at item and damage only, so a clean, renamed or enchanted diaper would get into an Ore Washer or
     * Centrifuge and block it.
     */
    public static boolean isProcessable(ItemStack stack) {
        if (stack == null) return false;
        Item item = stack.getItem();
        if (item instanceof ItemDiaper) {
            Undergarment u = Undergarment.of(stack);
            boolean used = u.getLiquids() > 0 || u.getSolids() > 0;
            return u.hasOnlyDiaperData() && used != u.isSoaked();
        }
        if (item instanceof ItemCleaningTool) return !ItemCleaningTool.isClean(stack);
        if (item == Item.getItemFromBlock(LHBlocks.UNDERPAD)) return stack.getItemDamage() > 0;
        return item == LHItems.FECES;
    }

    /** Tries to insert {@code stack} into the pail; returns true if at least one item was stored. */
    public boolean tryInsert(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0 || !isItemAllowed(stack)) return false;
        boolean inserted = false;
        if (stack.isStackable()) {
            for (int i = 0; i < SLOTS && stack.stackSize > 0; i++) {
                ItemStack cur = items[i];
                if (cur != null && cur.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(cur, stack)) {
                    int space = Math.min(getInventoryStackLimit(), cur.getMaxStackSize()) - cur.stackSize;
                    if (space > 0) {
                        int move = Math.min(space, stack.stackSize);
                        cur.stackSize += move;
                        stack.stackSize -= move;
                        inserted = true;
                    }
                }
            }
        }
        for (int i = 0; i < SLOTS && stack.stackSize > 0; i++) {
            if (items[i] == null) {
                items[i] = stack.copy();
                stack.stackSize = 0;
                inserted = true;
                break;
            }
        }
        if (inserted) markDirty();
        return inserted;
    }

    public boolean hasFreeSlot() {
        for (int i = 0; i < getSizeInventory(); i++) {
            if (getStackInSlot(i) == null) return true;
        }
        return false;
    }

    @Override
    public int getSizeInventory() {
        return SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return slot >= 0 && slot < SLOTS ? items[slot] : null;
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        if (items[slot] == null) return null;
        ItemStack out;
        if (items[slot].stackSize <= amount) {
            out = items[slot];
            items[slot] = null;
        } else {
            out = items[slot].splitStack(amount);
            if (items[slot].stackSize <= 0) items[slot] = null;
        }
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack s = items[slot];
        items[slot] = null;
        return s;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        items[slot] = stack;
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        markDirty();
    }

    @Override
    public String getInventoryName() {
        return "container.littlehorizons.diaper_pail";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return isItemAllowed(stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return isItemAllowed(stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return isProcessable(stack);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        for (int i = 0; i < SLOTS; i++) items[i] = null;
        NBTTagList list = nbt.getTagList("Items", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot < SLOTS) items[slot] = ItemStack.loadItemStackFromNBT(entry);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOTS; i++) {
            if (items[i] == null) continue;
            NBTTagCompound entry = new NBTTagCompound();
            entry.setByte("Slot", (byte) i);
            items[i].writeToNBT(entry);
            list.appendTag(entry);
        }
        nbt.setTag("Items", list);
    }

    /** The clients only need the mat; the contents are synced by the open window. */
    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("mat", (byte) (mat + 1));
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        int before = mat;
        mat = pkt.func_148857_g()
            .getByte("mat") - 1;
        if (mat != before) worldObj.func_147479_m(xCoord, yCoord, zCoord);
    }
}
