package com.littlehorizons.mod.mixin.late;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.Chat;
import com.littlehorizons.mod.items.ItemOnesie;
import com.littlehorizons.mod.undergarment.LockedPants;

/**
 * Onesies on BiblioCraft's Armor Stand: a right-click with a onesie puts it on, a sneaking right-click takes it off.
 * Without the latter the stand would swap it into the armor slot of the player.
 */
@Pseudo
@Mixin(targets = "jds.bibliocraft.blocks.BlockArmorStand", remap = false)
public abstract class MixinBlockArmorStand {

    private static final int CHEST = 1;

    /** The stand asks whether the player sneaks on the server only, and after it has checked its lock. */
    @Inject(
        method = "func_149727_a",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/EntityPlayer;func_70093_af()Z"),
        cancellable = true,
        remap = false)
    private void littlehorizons$onesie(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ, CallbackInfoReturnable<Boolean> cir) {
        // The upper half has a metadata of 4 or more and no inventory.
        TileEntity te = world.getTileEntity(x, world.getBlockMetadata(x, y, z) < 4 ? y : y - 1, z);
        if (!(te instanceof IInventory)) return;
        IInventory stand = (IInventory) te;
        ItemStack chest = stand.getStackInSlot(CHEST);
        if (player.isSneaking()) {
            if (chest == null || !(chest.getItem() instanceof ItemOnesie)) {
                if (world.getBlockMetadata(x, y, z) < 4 && LockedPants.isLocked(player)) {
                    Chat.warn(player, "message.littlehorizons.lockable_pants.stuck");
                    cir.setReturnValue(true);
                }
                return;
            }
            stand.setInventorySlotContents(CHEST, null);
            if (!player.inventory.addItemStackToInventory(chest)) player.dropPlayerItemWithRandomChoice(chest, false);
        } else {
            ItemStack held = player.getHeldItem();
            if (chest != null || held == null || !(held.getItem() instanceof ItemOnesie)) return;
            ItemStack one = held.copy();
            one.stackSize = 1;
            stand.setInventorySlotContents(CHEST, one);
            held.stackSize--;
            if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        }
        te.markDirty();
        player.inventoryContainer.detectAndSendChanges();
        cir.setReturnValue(true);
    }
}
