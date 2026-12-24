package com.littlehorizons.mod.mixin;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.undergarment.LockedPants;

/**
 * The leggings slot does not let go of its content while Lockable Plastic Pants are worn. Vanilla asks this for
 * clicks, shift-clicks, hotbar keys, swapping and dropping.
 */
@Mixin(Slot.class)
public abstract class MixinSlot {

    @Inject(method = "canTakeStack", at = @At("HEAD"), cancellable = true)
    private void littlehorizons$keepLockedDiaper(EntityPlayer player, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = (Slot) (Object) this;
        if (!(slot.inventory instanceof InventoryPlayer)) return;
        InventoryPlayer inventory = (InventoryPlayer) slot.inventory;
        ItemStack leggings = inventory.armorInventory[1];
        if (leggings == null || slot.getStack() != leggings) return;
        if (LockedPants.isLocked(inventory.player)) cir.setReturnValue(false);
    }
}
