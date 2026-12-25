package com.littlehorizons.mod.mixin.late;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.ItemOnesie;

/** The chest slot in the window of BiblioCraft's Armor Stand takes onesies; the player's own chest slot does not. */
@Pseudo
@Mixin(targets = "jds.bibliocraft.blocks.SlotArmorCuirass", remap = false)
public abstract class MixinSlotArmorCuirass {

    @Inject(method = "func_75214_a", at = @At("HEAD"), cancellable = true, remap = false)
    private void littlehorizons$allowOnesie(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack == null || !(stack.getItem() instanceof ItemOnesie)) return;
        if (!(((Slot) (Object) this).inventory instanceof InventoryPlayer)) cir.setReturnValue(true);
    }
}
