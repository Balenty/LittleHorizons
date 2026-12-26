package com.littlehorizons.mod.mixin.late;

import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.ItemBabyWear;
import com.littlehorizons.mod.items.ItemOnesie;

/**
 * Onesie, Mittens and Bonnet can be swapped for the worn one by clicking its Baubles slot. Only one can be worn, so the
 * slot would
 * refuse the new one; Baubles does not tell the item which slot it asks for.
 */
@Pseudo
@Mixin(targets = "baubles.common.container.SlotBauble", remap = false)
public abstract class MixinSlotBauble {

    @Inject(method = "func_75214_a", at = @At("HEAD"), cancellable = true, remap = false)
    private void littlehorizons$swapClothes(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack == null) return;
        if (!(stack.getItem() instanceof ItemOnesie) && !(stack.getItem() instanceof ItemBabyWear)) return;
        ItemStack worn = ((Slot) (Object) this).getStack();
        if (worn != null && worn.getItem() == stack.getItem()) cir.setReturnValue(true);
    }
}
