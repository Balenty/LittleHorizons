package com.littlehorizons.mod.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.ItemDiaper;
import com.littlehorizons.mod.undergarment.Undergarment;

/**
 * Allows water-soaked cloth diapers and Pull-Ups ({@code soaked: true} NBT) to be dried quickly in any Furnace
 * (consuming fuel) while preserving their exact diaper type and motive, without allowing dry or filled diapers to be
 * smelted.
 */
@Mixin(FurnaceRecipes.class)
public abstract class MixinFurnaceRecipes {

    @Inject(method = "getSmeltingResult", at = @At("HEAD"), cancellable = true)
    private void littlehorizons$drySoakedDiaper(ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        if (stack == null || !(stack.getItem() instanceof ItemDiaper)) return;
        Undergarment u = Undergarment.of(stack);
        if (u != null && u.isSoaked() && !u.type().plastic) {
            ItemStack dried = stack.copy();
            dried.stackSize = 1;
            Undergarment out = Undergarment.of(dried);
            if (out != null) {
                out.setSoaked(false);
                out.setBoosterType(Undergarment.BOOSTER_NONE);
            }
            cir.setReturnValue(dried);
        }
    }
}
