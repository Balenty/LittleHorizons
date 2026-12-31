package com.littlehorizons.mod.mixin.late;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.SizePotionBrewing;

/** Et Futurum replaces the Brewing Stand with its own one, which needs Blaze Powder and has its own brewing code. */
@Pseudo
@Mixin(targets = "ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand", remap = false)
public abstract class MixinTileEntityNewBrewingStand {

    @Shadow(remap = false)
    private ItemStack[] inventory;

    @Shadow(remap = false)
    private int fuel;

    @Inject(method = "canBrew", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void littlehorizons$canBrew(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && fuel > 0 && SizePotionBrewing.canBrew(inventory)) cir.setReturnValue(true);
    }

    @Inject(
        method = "brewPotions",
        at = @At(
            value = "INVOKE",
            target = "Lganymedes01/etfuturum/tileentities/TileEntityNewBrewingStand;canBrew()Z",
            shift = At.Shift.AFTER,
            remap = false),
        remap = false,
        require = 0)
    private void littlehorizons$brew(CallbackInfo ci) {
        if (fuel > 0) SizePotionBrewing.brew(inventory);
    }
}
