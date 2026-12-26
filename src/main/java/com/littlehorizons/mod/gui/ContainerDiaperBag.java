package com.littlehorizons.mod.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;

import com.littlehorizons.mod.items.ItemDiaperBag;

/**
 * 18-slot container backed by the NBT of the held {@link ItemDiaperBag}. The Changing Table can take things out of the
 * same bag while the window is open. The server therefore reads the contents again when they were changed from outside,
 * and never writes into another bag than the one that was opened.
 */
public class ContainerDiaperBag extends Container {

    private final int bagSlot;
    private final BagInventory bagInv;

    public ContainerDiaperBag(InventoryPlayer playerInv) {
        this.bagSlot = playerInv.currentItem;
        this.bagInv = new BagInventory(playerInv, bagSlot);

        for (int i = 0; i < ItemDiaperBag.SLOTS; i++) {
            int row = i / 9;
            int col = i % 9;
            addSlotToContainer(new FilteredSlot(bagInv, i, 8 + col * 18, 18 + row * 18));
        }
        int yOff = 68;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, yOff + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int hotbarIndex = col;
            addSlotToContainer(new Slot(playerInv, col, 8 + col * 18, yOff + 58) {

                @Override
                public boolean canTakeStack(EntityPlayer player) {
                    return hotbarIndex != bagSlot;
                }
            });
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return bagInv.isOpenBag();
    }

    @Override
    public void detectAndSendChanges() {
        bagInv.refresh();
        super.detectAndSendChanges();
    }

    @Override
    public ItemStack slotClick(int slotId, int clickedButton, int mode, EntityPlayer player) {
        // Prevent swapping the open bag itself or oversized unstackable stacks via number keys (mode 2).
        if (mode == 2) {
            if (clickedButton == bagSlot) return null;
            if (slotId >= 0 && slotId < ItemDiaperBag.SLOTS && clickedButton >= 0 && clickedButton < 9) {
                ItemStack hotbar = player.inventory.getStackInSlot(clickedButton);
                if (hotbar != null && hotbar.stackSize > hotbar.getMaxStackSize()) return null;
            }
        }
        if (!bagInv.isOpenBag()) return null;
        bagInv.refresh();
        return super.slotClick(slotId, clickedButton, mode, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();

        if (index < ItemDiaperBag.SLOTS) {
            if (!mergeItemStack(stack, ItemDiaperBag.SLOTS, inventorySlots.size(), true)) return null;
        } else {
            if (!ItemDiaperBag.isItemAllowed(stack)) return null;
            if (!mergeItemStack(stack, 0, ItemDiaperBag.SLOTS, false)) return null;
        }

        if (stack.stackSize <= 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        return copy;
    }

    private static final class FilteredSlot extends Slot {

        FilteredSlot(IInventory inv, int index, int x, int y) {
            super(inv, index, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return ItemDiaperBag.isItemAllowed(stack);
        }
    }

    private static final class BagInventory implements IInventory {

        private final InventoryPlayer playerInv;
        private final int bagSlot;
        private final ItemStack bag;
        private final ItemStack[] items;
        /** The list in the bag's NBT that {@link #items} was read from or written to. */
        private NBTBase known;

        BagInventory(InventoryPlayer playerInv, int bagSlot) {
            this.playerInv = playerInv;
            this.bagSlot = bagSlot;
            this.bag = playerInv.getStackInSlot(bagSlot);
            this.items = ItemDiaperBag.readContents(bag);
            this.known = ItemDiaperBag.contentsTag(bag);
        }

        /** Client: any bag will do, the server replaces the stack there with every update. */
        boolean isOpenBag() {
            ItemStack held = playerInv.getStackInSlot(bagSlot);
            if (held == null || !(held.getItem() instanceof ItemDiaperBag)) return false;
            return playerInv.player.worldObj.isRemote || held == bag;
        }

        /** Server side: takes over what something else has changed in the bag. */
        void refresh() {
            if (playerInv.player.worldObj.isRemote || !isOpenBag()) return;
            NBTBase current = ItemDiaperBag.contentsTag(bag);
            if (current == known) return;
            ItemStack[] fresh = ItemDiaperBag.readContents(bag);
            System.arraycopy(fresh, 0, items, 0, items.length);
            known = current;
        }

        @Override
        public int getSizeInventory() {
            return ItemDiaperBag.SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot >= 0 && slot < items.length ? items[slot] : null;
        }

        @Override
        public ItemStack decrStackSize(int slot, int amount) {
            refresh();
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
            return null;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            refresh();
            items[slot] = stack;
            if (stack != null && stack.stackSize > getInventoryStackLimit()) {
                stack.stackSize = getInventoryStackLimit();
            }
            markDirty();
        }

        @Override
        public String getInventoryName() {
            return "container.littlehorizons.diaper_bag";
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
        public void markDirty() {
            if (!isOpenBag()) return;
            ItemStack held = playerInv.getStackInSlot(bagSlot);
            ItemDiaperBag.writeContents(held, items);
            known = ItemDiaperBag.contentsTag(held);
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer player) {
            return true;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {
            markDirty();
        }

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return ItemDiaperBag.isItemAllowed(stack);
        }
    }
}
