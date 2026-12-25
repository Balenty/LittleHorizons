package com.littlehorizons.mod.mixin;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.renderer.entity.RenderBiped;
import net.minecraft.entity.EntityLiving;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.client.model.ModelOnesie;
import com.littlehorizons.mod.items.ItemOnesie;

/**
 * Draws a onesie in the chest slot, which is not armor and would stay invisible. This is how Et Futurum's Armor Stand
 * shows it, see mixin/late/MixinEntityArmourStand.
 */
@Mixin(RenderBiped.class)
public abstract class MixinRenderBiped {

    @Shadow
    public ModelBiped modelBipedMain;

    @Inject(method = "renderEquippedItems(Lnet/minecraft/entity/EntityLiving;F)V", at = @At("RETURN"))
    private void littlehorizons$drawOnesie(EntityLiving entity, float partialTicks, CallbackInfo ci) {
        ItemStack chest = entity.getEquipmentInSlot(3);
        if (chest == null || !(chest.getItem() instanceof ItemOnesie)) return;
        ModelOnesie.renderOnStand(chest.getItemDamage(), entity.getEquipmentInSlot(2), modelBipedMain);
    }
}
