package com.littlehorizons.mod.mixin.late;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;

import com.littlehorizons.mod.items.ItemBabyPowderTin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import betterquesting.api.utils.RenderUtils;

/**
 * No durability bar on the Baby Powder Bottle and the Baby Bowl in the quest windows: there it stands for "empty" or
 * "full", and the icon
 * already shows that. All item drawing of Better Questing ends in this one method. Inventories keep the bar.
 */
@Mixin(value = RenderUtils.class, remap = false)
public abstract class MixinRenderUtils {

    private static final String RENDER = "RenderItemStack(Lnet/minecraft/client/Minecraft;"
        + "Lnet/minecraft/item/ItemStack;IIFLjava/lang/String;I)V";

    @WrapMethod(method = RENDER, remap = false)
    private static void littlehorizons$withoutDurabilityBar(Minecraft mc, ItemStack stack, int x, int y, float z,
        String text, int color, Operation<Void> original) {
        ItemBabyPowderTin.hideDurabilityBar = true;
        try {
            original.call(mc, stack, x, y, z, text, color);
        } finally {
            ItemBabyPowderTin.hideDurabilityBar = false;
        }
    }
}
