package com.littlehorizons.mod.items;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.littlehorizons.mod.LHConfig;

/**
 * The size potions are made in the Brewing Stand: a brewed potion with exactly the right damage value + Sugar. The game
 * only knows brewing recipes from potion to potion, so the Brewing Stands ask here (see the mixins).
 */
public final class SizePotionBrewing {

    /** Damage values of the Potion of Regeneration II (0:22) and the Potion of Strength II (1:30). */
    public static final int REGENERATION_II = 8225;
    public static final int STRENGTH_II = 8233;

    /** Slots 0 to 2 are the bottles. */
    private static final int BOTTLES = 3;
    private static final int INGREDIENT = 3;

    private SizePotionBrewing() {}

    /** True if Sugar turns at least one of the bottles into a size potion. */
    public static boolean canBrew(ItemStack[] slots) {
        ItemStack ingredient = slots[INGREDIENT];
        if (!LHConfig.sizePotions || ingredient == null
            || ingredient.stackSize <= 0
            || ingredient.getItem() != Items.sugar) return false;
        for (int i = 0; i < BOTTLES; i++) {
            if (resultOf(slots[i]) != null) return true;
        }
        return false;
    }

    /** Only swaps the bottles, the Brewing Stand uses up the Sugar itself. */
    public static void brew(ItemStack[] slots) {
        if (!canBrew(slots)) return;
        for (int i = 0; i < BOTTLES; i++) {
            Item result = resultOf(slots[i]);
            if (result != null) slots[i] = new ItemStack(result, slots[i].stackSize);
        }
    }

    private static Item resultOf(ItemStack bottle) {
        if (bottle == null || bottle.getItem() != Items.potionitem) return null;
        int damage = bottle.getItemDamage();
        return damage == REGENERATION_II ? LHItems.POTION_SHRINKING
            : damage == STRENGTH_II ? LHItems.POTION_GROWTH : null;
    }
}
