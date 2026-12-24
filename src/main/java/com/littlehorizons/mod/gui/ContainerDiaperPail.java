package com.littlehorizons.mod.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.blocks.TileEntityDiaperPail;

/** 18-slot container for {@link TileEntityDiaperPail}. */
public class ContainerDiaperPail extends Container {

    private final TileEntityDiaperPail pail;

    public ContainerDiaperPail(InventoryPlayer playerInv, TileEntityDiaperPail pail) {
        this.pail = pail;
        for (int i = 0; i < TileEntityDiaperPail.SLOTS; i++) {
            int row = i / 9;
            int col = i % 9;
            addSlotToContainer(new Slot(pail, i, 8 + col * 18, 18 + row * 18) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return TileEntityDiaperPail.isItemAllowed(stack);
                }
            });
        }
        int yOff = 68;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, yOff + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInv, col, 8 + col * 18, yOff + 58));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return pail.isUseableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();

        if (index < TileEntityDiaperPail.SLOTS) {
            if (!mergeItemStack(stack, TileEntityDiaperPail.SLOTS, inventorySlots.size(), true)) return null;
        } else {
            if (!TileEntityDiaperPail.isItemAllowed(stack)) return null;
            if (!mergeItemStack(stack, 0, TileEntityDiaperPail.SLOTS, false)) return null;
        }

        if (stack.stackSize <= 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        return copy;
    }
}
