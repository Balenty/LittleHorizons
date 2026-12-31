package com.littlehorizons.mod.mixin.late;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.integration.NEIBrewing;

/** NEI's Brewing page only looks for recipes of the potions of the game. */
@Pseudo
@Mixin(targets = "codechicken.nei.recipe.BrewingRecipeHandler", remap = false)
public abstract class MixinBrewingRecipeHandler {

    @Inject(
        method = "loadCraftingRecipes(Lnet/minecraft/item/ItemStack;)V",
        at = @At("RETURN"),
        remap = false,
        require = 0)
    private void littlehorizons$loadSizePotions(ItemStack result, CallbackInfo ci) {
        NEIBrewing.addRecipes(this, result);
    }
}
