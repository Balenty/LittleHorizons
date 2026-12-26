package com.littlehorizons.mod.mixin.late;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.ItemBabyBowl;
import com.littlehorizons.mod.items.ItemBabyPowderTin;
import com.littlehorizons.mod.items.ItemDiaperPack;
import com.littlehorizons.mod.undergarment.PrintedDiaper;

import betterquesting.api.utils.ItemComparison;

/**
 * Better Questing ignores the damage value of tool-like items, and that is where the Baby Powder Bottle keeps its
 * charges and the Baby Bowl its spoons. An empty bottle or bowl and one with something in it (partly used ones
 * included)
 * count as different items in quests, but every sort of food is the same.
 * A delivery quest only takes full Diaper Packs, no opened ones.
 * A quest can also ask for any printed diaper, see {@link PrintedDiaper}.
 */
@Mixin(value = ItemComparison.class, remap = false)
public abstract class MixinItemComparison {

    @Inject(
        method = "StackMatch(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;ZZ)Z",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private static void littlehorizons$emptyBottle(ItemStack first, ItemStack second, boolean nbtCheck,
        boolean partialNbt, CallbackInfoReturnable<Boolean> cir) {
        if (first == null || second == null) return;
        if (PrintedDiaper.isAny(first) || PrintedDiaper.isAny(second)) {
            boolean firstIsAny = PrintedDiaper.isAny(first);
            cir.setReturnValue(PrintedDiaper.matches(firstIsAny ? first : second, firstIsAny ? second : first));
            return;
        }
        if (first.getItem() instanceof ItemBabyBowl && first.getItem() == second.getItem()) {
            cir.setReturnValue(ItemBabyBowl.isEmpty(first) == ItemBabyBowl.isEmpty(second));
            return;
        }
        if (first.getItem() instanceof ItemDiaperPack && first.getItem() == second.getItem()) {
            if (ItemDiaperPack.getLeft(first) != ItemDiaperPack.getLeft(second)) cir.setReturnValue(false);
            return;
        }
        if (!(first.getItem() instanceof ItemBabyPowderTin) || first.getItem() != second.getItem()) return;
        if (ItemBabyPowderTin.isEmpty(first) != ItemBabyPowderTin.isEmpty(second)) cir.setReturnValue(false);
    }
}
