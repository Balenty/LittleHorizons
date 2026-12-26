package com.littlehorizons.mod.mixin.late;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.integration.DiaperRecipeLookup;

/**
 * GregTech 5 calls {@code findFallback} when no registered recipe matches the inputs. This offers the recipes for used,
 * boosted and patterned diapers, which would otherwise need one registered recipe per NBT combination.
 * The Printer and the Unpackager have their own versions of that method.
 * Only loaded when GregTech is installed, see {@link com.littlehorizons.mod.integration.LateMixins}.
 */
@Pseudo // GregTech is not on the compile classpath
@Mixin(
    targets = { "gregtech.api.recipe.RecipeMapBackend", "gregtech.api.recipe.maps.PrinterBackend",
        "gregtech.api.recipe.maps.UnpackagerBackend" },
    remap = false)
public abstract class MixinRecipeMapBackend {

    @Inject(method = "findFallback", at = @At("HEAD"), cancellable = true, remap = false)
    private void littlehorizons$findDiaperRecipe(ItemStack[] items, FluidStack[] fluids, ItemStack specialSlot,
        CallbackInfoReturnable<Object> cir) {
        Object recipe = DiaperRecipeLookup.findRecipe(this, items, fluids);
        if (recipe != null) cir.setReturnValue(recipe);
    }
}
