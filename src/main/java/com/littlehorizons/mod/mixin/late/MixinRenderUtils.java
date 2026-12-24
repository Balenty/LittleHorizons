package com.littlehorizons.mod.mixin.late;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.items.ItemBabyPowderTin;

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

    @Inject(method = RENDER, at = @At("HEAD"), remap = false)
    private static void littlehorizons$hideBar(Minecraft mc, ItemStack stack, int x, int y, float z, String text,
        int color, CallbackInfo ci) {
        ItemBabyPowderTin.hideDurabilityBar = true;
    }

    @Inject(method = RENDER, at = @At("RETURN"), remap = false)
    private static void littlehorizons$showBar(Minecraft mc, ItemStack stack, int x, int y, float z, String text,
        int color, CallbackInfo ci) {
        ItemBabyPowderTin.hideDurabilityBar = false;
    }
}
