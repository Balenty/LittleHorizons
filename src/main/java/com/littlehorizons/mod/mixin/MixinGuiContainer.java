package com.littlehorizons.mod.mixin;

import net.minecraft.client.gui.inventory.GuiContainer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.client.SizeBuff;

/** Shows Shrinking / Growth beside the inventory: after the window, before the held item and the tooltips. */
@Mixin(GuiContainer.class)
public class MixinGuiContainer {

    @Inject(
        method = "drawScreen",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/inventory/GuiContainer;drawGuiContainerForegroundLayer(II)V",
            shift = At.Shift.AFTER),
        require = 0)
    private void littlehorizons$drawSizeBuff(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        SizeBuff.draw((GuiContainer) (Object) this);
    }
}
