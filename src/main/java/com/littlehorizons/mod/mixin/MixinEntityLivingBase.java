package com.littlehorizons.mod.mixin;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.littlehorizons.mod.items.ItemFootwear;
import com.littlehorizons.mod.items.LHItems;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

/** With Grippy Socks ice is no more slippery than normal ground. */
@Mixin(EntityLivingBase.class)
public abstract class MixinEntityLivingBase {

    private static final float NORMAL_GROUND = 0.6F;

    @ModifyExpressionValue(
        method = "moveEntityWithHeading",
        at = @At(value = "FIELD", target = "Lnet/minecraft/block/Block;slipperiness:F"))
    private float littlehorizons$gripOnIce(float slipperiness) {
        if (slipperiness <= NORMAL_GROUND) return slipperiness;
        return ItemFootwear.isWearing((EntityLivingBase) (Object) this, LHItems.GRIPPY_SOCKS) ? NORMAL_GROUND
            : slipperiness;
    }
}
