package com.littlehorizons.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerControllerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.blocks.BlockDiaperShelf;

/**
 * Creative left-clicks on the front of a Diaper Shelf take an item (see {@code LHEvents.onCreativeShelfClick}). The
 * client must not remove the block in advance, and holding the button must not repeat the click.
 */
@Mixin(PlayerControllerMP.class)
public abstract class MixinPlayerControllerMP {

    /** The click packet is already sent at this point, so the server still handles the click. */
    @Inject(method = "clickBlockCreative", at = @At("HEAD"), cancellable = true)
    private static void littlehorizons$keepShelf(Minecraft mc, PlayerControllerMP controller, int x, int y, int z,
        int side, CallbackInfo ci) {
        if (BlockDiaperShelf.isShelfFront(mc.theWorld, x, y, z, side)) ci.cancel();
    }

    @Inject(method = "onPlayerDamageBlock", at = @At("HEAD"), cancellable = true)
    private void littlehorizons$noRepeatedShelfClick(int x, int y, int z, int side, CallbackInfo ci) {
        PlayerControllerMP self = (PlayerControllerMP) (Object) this;
        if (self.isInCreativeMode()
            && BlockDiaperShelf.isShelfFront(Minecraft.getMinecraft().theWorld, x, y, z, side)) {
            ci.cancel();
        }
    }
}
