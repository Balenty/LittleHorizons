package com.littlehorizons.mod.metabolism;

import java.lang.reflect.Method;

import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;

/**
 * Reads how much hunger a food restores. ItemFood's method for that has no stable readable name in 1.7.10
 * (func_150905_g, "getHealAmount" in some mappings), so it is looked up by reflection under both names.
 */
public final class FoodUtil {

    private static Method healAmount;
    private static boolean lookedUp;

    private FoodUtil() {}

    /** Hunger points (half drumsticks) the item restores, or -1 if it is not an ItemFood or the value is unknown. */
    public static int hungerOf(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemFood)) return -1;
        if (!lookedUp) {
            lookedUp = true;
            for (String name : new String[] { "func_150905_g", "getHealAmount" }) {
                try {
                    healAmount = ItemFood.class.getMethod(name, ItemStack.class);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // try the next name
                }
            }
        }
        if (healAmount == null) return -1;
        try {
            return (Integer) healAmount.invoke(stack.getItem(), stack);
        } catch (Exception e) {
            return -1;
        }
    }
}
