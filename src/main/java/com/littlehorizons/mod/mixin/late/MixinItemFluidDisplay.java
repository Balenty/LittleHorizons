package com.littlehorizons.mod.mixin.late;

import java.util.List;

import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.littlehorizons.mod.items.ItemFormula;
import com.littlehorizons.mod.items.LHItems;

/**
 * GregTech looks up the formula of a fluid through its materials, and Acrylic Acid is none. All fluid tooltips of the
 * pack (GregTech's fluid display, NEI's own fluid item through ChromaticTooltips, machine tanks) call this method.
 * Client only: the method does not exist on a dedicated server.
 */
@Pseudo // GregTech is not on the compile classpath
@Mixin(targets = "gregtech.common.items.ItemFluidDisplay", remap = false)
public abstract class MixinItemFluidDisplay {

    @Inject(method = "addTooltipForFluid", at = @At("TAIL"), remap = false)
    private static void littlehorizons$addFormula(Fluid fluid, List<String> tooltip, CallbackInfo ci) {
        if (fluid != null && fluid == LHItems.ACRYLIC_ACID) {
            tooltip.add(ItemFormula.format(ItemFormula.ACRYLIC_ACID));
        }
    }
}
