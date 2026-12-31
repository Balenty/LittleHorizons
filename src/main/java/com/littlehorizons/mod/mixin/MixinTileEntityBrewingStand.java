package com.littlehorizons.mod.mixin;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityBrewingStand;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.littlehorizons.mod.items.SizePotionBrewing;

/** Brews the size potions, see {@link SizePotionBrewing}. */
@Mixin(TileEntityBrewingStand.class)
public abstract class MixinTileEntityBrewingStand {

    @Shadow
    private ItemStack[] brewingItemStacks;

    @Inject(method = "canBrew", at = @At("RETURN"), cancellable = true, require = 0)
    private void littlehorizons$canBrew(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && SizePotionBrewing.canBrew(brewingItemStacks)) cir.setReturnValue(true);
    }

    /** After the check and before the game changes the bottles; it then leaves the finished size potions alone. */
    @Inject(
        method = "brewPotions",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/tileentity/TileEntityBrewingStand;canBrew()Z",
            shift = At.Shift.AFTER),
        require = 0)
    private void littlehorizons$brew(CallbackInfo ci) {
        SizePotionBrewing.brew(brewingItemStacks);
    }
}
