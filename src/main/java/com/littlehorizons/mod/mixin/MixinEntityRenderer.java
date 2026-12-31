package com.littlehorizons.mod.mixin;

import net.minecraft.client.renderer.EntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.client.SizeCamera;

/**
 * The game looks for the block under the crosshair once per tick, too, outside of a frame. That one is used for clicks,
 * so it must start at the moved camera as well.
 */
@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Unique
    private boolean littlehorizons$moved;

    @Inject(method = "getMouseOver", at = @At("HEAD"), require = 0)
    private void littlehorizons$beforePick(float partialTicks, CallbackInfo ci) {
        littlehorizons$moved = SizeCamera.push(partialTicks);
    }

    @Inject(method = "getMouseOver", at = @At("RETURN"), require = 0)
    private void littlehorizons$afterPick(float partialTicks, CallbackInfo ci) {
        if (littlehorizons$moved) SizeCamera.pop();
        littlehorizons$moved = false;
    }
}
