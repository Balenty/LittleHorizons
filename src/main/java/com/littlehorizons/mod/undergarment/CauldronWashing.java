package com.littlehorizons.mod.undergarment;

import net.minecraft.item.ItemStack;

/** Shared by the right-click and the "thrown into a cauldron" washing. */
public final class CauldronWashing {

    private CauldronWashing() {}

    /**
     * Washes a used cloth/pull-up diaper in the stack (wetness and messiness 0, {@code soaked = true} so it must be
     * dried before use). Plastic diapers cannot be washed. Returns how many feces the washing gives (0 if only wet), or
     * -1 if the item cannot be washed.
     */
    public static int wash(ItemStack stack) {
        Undergarment u = Undergarment.of(stack);
        if (u == null || u.type().plastic) return -1;
        int liquids = u.getLiquids();
        int solids = u.getSolids();
        if (liquids + solids <= 0) return -1;
        u.setLiquids(0);
        u.setSolids(0);
        u.setBoosted(false);
        u.setSoaked(true);
        return solids;
    }
}
