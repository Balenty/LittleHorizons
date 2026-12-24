package com.littlehorizons.mod.items;

import net.minecraft.item.ItemStack;

/**
 * The fillings of the Baby Bowl, one for each drink of the Baby Bottle and in the same order. A spoon does exactly what
 * a sip of its {@link #drink} does. The bowl stores the key; the old single servings ({@link ItemBabyFood}) use the
 * ordinal as damage value, so never change keys or order.
 */
public enum BabyFoodSort {

    PORRIDGE("porridge", 0xEBD9A8, BottleFill.MILK),
    SWEET_PORRIDGE("sweet_porridge", 0xF7E6B0, BottleFill.SWEET_MILK),
    COCOA("cocoa", 0x8A5A3A, BottleFill.COCOA_MILK),
    BANANA("banana", 0xFFE05C, BottleFill.BANANA_MILK),
    STRAWBERRY("strawberry", 0xF2647F, BottleFill.STRAWBERRY_MILK),
    HONEY("honey", 0xF0A92E, BottleFill.HONEY_MILK),
    APPLE("apple", 0xD3DB7A, BottleFill.APPLE_JUICE),
    ORANGE("orange", 0xFFA531, BottleFill.ORANGE_JUICE),
    GRAPE("grape", 0x8E4DB4, BottleFill.GRAPE_JUICE),
    CARROT("carrot", 0xF0711E, BottleFill.CARROT_JUICE),
    MELON("melon", 0xF0564E, BottleFill.TEA),
    VEGETABLES("vegetables", 0x8FAE46, BottleFill.VEGETABLE_SOUP),
    COCONUT("coconut", 0xF6F4EC, BottleFill.COCONUT_MILK);

    public final String key;
    public final int color;
    /** Has the same effect. */
    public final BottleFill drink;

    /**
     * Ingredients that fill a bowl, an ItemStack or an ore dictionary name each. Set in LHRecipes; without a recipe it
     * stays null, and the sort is not listed in NEI and the creative tab.
     */
    public Object[] ingredients;

    BabyFoodSort(String key, int color, BottleFill drink) {
        this.key = key;
        this.color = color;
        this.drink = drink;
    }

    /** The food in a Baby Bowl, or null if it is empty. A bowl with food but without a (known) tag holds Porridge. */
    public static BabyFoodSort inBowl(ItemStack stack) {
        if (RefillableMeal.isEmpty(stack)) return null;
        String name = RefillableMeal.fillKey(stack);
        for (BabyFoodSort sort : values()) {
            if (sort.key.equals(name)) return sort;
        }
        return PORRIDGE;
    }

    /** The sort of an old single serving. */
    public static BabyFoodSort of(ItemStack stack) {
        BabyFoodSort[] all = values();
        int damage = stack.getItemDamage();
        return all[damage < 0 || damage >= all.length ? 0 : damage];
    }

    public boolean isCraftable() {
        return ingredients != null;
    }

    /** A full Baby Bowl of this sort. */
    public ItemStack createFull() {
        return RefillableMeal.createFull(LHItems.BABY_BOWL, key);
    }
}
