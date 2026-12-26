package com.littlehorizons.mod.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.client.model.ModelClothes;
import com.littlehorizons.mod.integration.BaublesIntegration;
import com.littlehorizons.mod.items.LHItems;

/**
 * Draws the worn Mittens in first person, wherever the arm is visible: with an empty hand and on both sides of a map.
 */
@Mixin(RenderPlayer.class)
public abstract class MixinRenderPlayer {

    @Shadow
    public ModelBiped modelBipedMain;

    @Inject(method = "renderFirstPersonArm", at = @At("RETURN"))
    private void littlehorizons$drawMitten(EntityPlayer player, CallbackInfo ci) {
        int design = BaublesIntegration.getWornMeta(player, LHItems.MITTENS);
        if (design < 0) return;
        ModelClothes.renderFirstPersonMitten(modelBipedMain, design);
        // Vanilla binds the skin only once for the two arms that hold a map.
        if (player instanceof AbstractClientPlayer) {
            Minecraft.getMinecraft()
                .getTextureManager()
                .bindTexture(((AbstractClientPlayer) player).getLocationSkin());
        }
    }
}
