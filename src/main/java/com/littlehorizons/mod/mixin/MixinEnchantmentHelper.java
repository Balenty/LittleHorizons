package com.littlehorizons.mod.mixin;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.littlehorizons.mod.undergarment.BoosterType;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

/**
 * Vanilla sums up the enchantments of all worn armor here (cap, randomness and damage sources follow afterwards). A
 * diaper with a booster takes part with the levels of its booster, without an enchantment tag on the item.
 */
@Mixin(EnchantmentHelper.class)
public abstract class MixinEnchantmentHelper {

    @ModifyExpressionValue(
        method = "applyEnchantmentModifier",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/item/ItemStack;getEnchantmentTagList()Lnet/minecraft/nbt/NBTTagList;"))
    private static NBTTagList littlehorizons$addBoosterProtection(NBTTagList original, ItemStack stack,
        Object modifier) {
        return BoosterType.effectiveEnchantments(stack);
    }
}
